package com.example.proyectoappsmobiles.ui.utp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyectoappsmobiles.data.local.entity.ActivityQuestionEntity
import com.example.proyectoappsmobiles.data.local.entity.ContentEntity
import com.example.proyectoappsmobiles.data.local.entity.OaEntity
import com.example.proyectoappsmobiles.data.local.entity.SubjectEntity
import com.example.proyectoappsmobiles.data.local.entity.SubjectTestEntity
import com.example.proyectoappsmobiles.data.local.entity.UnitEntity
import com.example.proyectoappsmobiles.data.model.ContentStatus
import com.example.proyectoappsmobiles.data.model.TestApprovalStatus
import com.example.proyectoappsmobiles.data.repository.AppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class UtpViewModel(private val repository: AppRepository) : ViewModel() {

    private val _contents = MutableStateFlow<List<ContentEntity>>(emptyList())
    val contents: StateFlow<List<ContentEntity>> = _contents.asStateFlow()

    private val _oas = MutableStateFlow<List<OaEntity>>(emptyList())
    val oas: StateFlow<List<OaEntity>> = _oas.asStateFlow()

    private val _units = MutableStateFlow<List<UnitEntity>>(emptyList())
    val units: StateFlow<List<UnitEntity>> = _units.asStateFlow()

    private val _subjects = MutableStateFlow<List<SubjectEntity>>(emptyList())
    val subjects: StateFlow<List<SubjectEntity>> = _subjects.asStateFlow()

    private val _subjectTests = MutableStateFlow<List<SubjectTestEntity>>(emptyList())
    val subjectTests: StateFlow<List<SubjectTestEntity>> = _subjectTests.asStateFlow()

    private val _questions = MutableStateFlow<List<ActivityQuestionEntity>>(emptyList())
    val questions: StateFlow<List<ActivityQuestionEntity>> = _questions.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getAllContents().collect { list ->
                _contents.value = list
            }
        }
        viewModelScope.launch {
            repository.getAllOas().collect { list ->
                _oas.value = list
            }
        }
        viewModelScope.launch {
            repository.getAllUnits().collect { list ->
                _units.value = list
            }
        }
        viewModelScope.launch {
            repository.getAllSubjects().collect { list ->
                _subjects.value = list
            }
        }
        viewModelScope.launch {
            repository.getAllTests().collect { list ->
                _subjectTests.value = list
            }
        }
        viewModelScope.launch {
            repository.getAllQuestions().collect { list ->
                _questions.value = list
            }
        }
        refreshTests()
    }

    fun refreshTests() {
        viewModelScope.launch {
            repository.syncTestsFromFirebase()
        }
    }

    fun updateStatus(contentId: String, newStatus: ContentStatus) {
        viewModelScope.launch {
            repository.updateContentStatus(contentId, newStatus)
        }
    }

    fun toggleOaEnabled(oa: OaEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.setOaEnabled(oa, enabled)
        }
    }

    fun updateTestApprovalStatus(test: SubjectTestEntity, newStatus: TestApprovalStatus) {
        viewModelScope.launch {
            repository.updateTestApprovalStatus(test, newStatus)
        }
    }
}
