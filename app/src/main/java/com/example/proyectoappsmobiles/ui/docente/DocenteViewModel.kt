package com.example.proyectoappsmobiles.ui.docente

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyectoappsmobiles.data.local.entity.OaEntity
import com.example.proyectoappsmobiles.data.local.entity.PedagogicalReportEntity
import com.example.proyectoappsmobiles.data.local.entity.SubjectEntity
import com.example.proyectoappsmobiles.data.local.entity.TeacherConfigEntity
import com.example.proyectoappsmobiles.data.remote.NetworkModule
import com.example.proyectoappsmobiles.data.repository.AppRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class SubjectTestItem(
    val id: String,
    val subjectId: String,
    val title: String,
    val description: String,
    val isPublished: Boolean = false,
    val attachedFileName: String? = null,
    val attachedFilePath: String? = null
)

class DocenteViewModel(private val repository: AppRepository) : ViewModel() {

    private val _subjects = MutableStateFlow<List<SubjectEntity>>(emptyList())
    val subjects: StateFlow<List<SubjectEntity>> = _subjects.asStateFlow()

    private val _selectedSubject = MutableStateFlow<SubjectEntity?>(null)
    val selectedSubject: StateFlow<SubjectEntity?> = _selectedSubject.asStateFlow()

    private val _oas = MutableStateFlow<List<OaEntity>>(emptyList())
    val oas: StateFlow<List<OaEntity>> = _oas.asStateFlow()

    private val _teacherConfigs = MutableStateFlow<List<TeacherConfigEntity>>(emptyList())
    val teacherConfigs: StateFlow<List<TeacherConfigEntity>> = _teacherConfigs.asStateFlow()

    private val _reports = MutableStateFlow<List<PedagogicalReportEntity>>(emptyList())
    val reports: StateFlow<List<PedagogicalReportEntity>> = _reports.asStateFlow()

    private val allTests = MutableStateFlow<List<SubjectTestItem>>(emptyList())

    private val _subjectTests = MutableStateFlow<List<SubjectTestItem>>(emptyList())
    val subjectTests: StateFlow<List<SubjectTestItem>> = _subjectTests.asStateFlow()

    private var subjectDataJob: Job? = null

    init {
        viewModelScope.launch {
            repository.getAllSubjects().collect { list ->
                if (list.isNotEmpty()) {
                    _subjects.value = list
                    ensureDefaultTests(list)
                }
            }
        }
        viewModelScope.launch {
            repository.getAllTeacherConfigs().collect { list ->
                if (list.isNotEmpty()) {
                    _teacherConfigs.value = list
                }
            }
        }
        refreshFromBackend()
    }


    fun refreshFromBackend() {
        viewModelScope.launch {
            try {
                val remoteSubjects = NetworkModule.apiService.getSubjects()
                if (remoteSubjects.isNotEmpty()) {
                    _subjects.value = remoteSubjects
                    ensureDefaultTests(remoteSubjects)

                    val remoteTests = remoteSubjects.flatMap { subject ->
                        try {
                            NetworkModule.apiService.getTestsBySubject(subject.id)
                        } catch (_: Exception) {
                            emptyList()
                        }
                    }
                    if (remoteTests.isNotEmpty()) {
                        allTests.value = remoteTests
                        val currentSubjectId = _selectedSubject.value?.id
                        if (currentSubjectId != null) {
                            _subjectTests.value =
                                remoteTests.filter { it.subjectId == currentSubjectId }
                        }
                    }
                }

                val remoteConfigs = NetworkModule.apiService.getTeacherConfigs()
                if (remoteConfigs.isNotEmpty()) {
                    _teacherConfigs.value = remoteConfigs
                }
            } catch (_: Exception) {
                // Si el backend no está disponible, se conservan los datos locales
            }
        }
    }

    private fun ensureDefaultTests(subjectList: List<SubjectEntity>) {
        if (subjectList.isEmpty()) return

        val existing = allTests.value
        val existingSubjectIds = existing.map { it.subjectId }.toSet()
        val created = mutableListOf<SubjectTestItem>()

        for (subject in subjectList) {
            if (subject.id !in existingSubjectIds) {
                created.add(
                    SubjectTestItem(
                        id = "${subject.id}_test_1",
                        subjectId = subject.id,
                        title = "Prueba 1 • Evaluación Inicial",
                        description = "Revisa los contenidos base de ${subject.title}.",
                        isPublished = false
                    )
                )
                created.add(
                    SubjectTestItem(
                        id = "${subject.id}_test_2",
                        subjectId = subject.id,
                        title = "Prueba 2 • Evaluación Intermedia",
                        description = "Aplicación práctica de objetivos de ${subject.title}.",
                        isPublished = false
                    )
                )
                created.add(
                    SubjectTestItem(
                        id = "${subject.id}_test_3",
                        subjectId = subject.id,
                        title = "Prueba 3 • Evaluación Final",
                        description = "Evaluación integradora de unidad para ${subject.title}.",
                        isPublished = false
                    )
                )
            }
        }

        if (created.isNotEmpty()) {
            allTests.value = existing + created
        }

        val currentSubjectId = _selectedSubject.value?.id
        if (currentSubjectId != null) {
            _subjectTests.value = allTests.value.filter { it.subjectId == currentSubjectId }
        }
    }

    fun selectSubject(subject: SubjectEntity) {
        _selectedSubject.value = subject
        _subjectTests.value = allTests.value.filter { it.subjectId == subject.id }

        subjectDataJob?.cancel()
        subjectDataJob = viewModelScope.launch {
            try {
                val remoteTests = NetworkModule.apiService.getTestsBySubject(subject.id)
                if (remoteTests.isNotEmpty()) {
                    val others = allTests.value.filter { it.subjectId != subject.id }
                    allTests.value = others + remoteTests
                    _subjectTests.value = remoteTests
                }
            } catch (_: Exception) {
                // Mantiene las pruebas ya cargadas en memoria si falla la red
            }

            combine(
                repository.getUnitsForSubject(subject.id),
                repository.getAllOas()
            ) { units, allOas ->
                val unitIds = units.map { it.id }.toSet()
                allOas.filter { it.unitId in unitIds }
            }.collect { filteredOas ->
                _oas.value = filteredOas
                val oaCodes = filteredOas.map { it.code }.toSet()

                repository.getAllReports().collect { allReports ->
                    _reports.value = allReports.filter { report ->
                        report.subjectTitle.equals(subject.title, ignoreCase = true) ||
                                report.oaCode in oaCodes
                    }
                }
            }
        }
    }

    fun toggleTestPublished(testId: String, publish: Boolean) {
        val updatedAll = allTests.value.map { item ->
            if (item.id == testId) {
                item.copy(isPublished = publish)
            } else {
                item
            }
        }
        allTests.value = updatedAll

        val currentSubjectId = _selectedSubject.value?.id
        if (currentSubjectId != null) {
            _subjectTests.value = updatedAll.filter { it.subjectId == currentSubjectId }
        }

        viewModelScope.launch {
            try {
                NetworkModule.apiService.toggleTestPublish(
                    testId = testId,
                    body = mapOf("isPublished" to publish)
                )
            } catch (_: Exception) {
                // Mantiene el estado actualizado en la UI si no hay red
            }
        }
    }

    fun updateMaxAttempts(oaId: String, newAttempts: Int) {
        viewModelScope.launch {
            val current = _teacherConfigs.value.find { it.oaId == oaId }
                ?: TeacherConfigEntity(oaId = oaId, maxAttemptsAllowed = newAttempts)
            val updated = current.copy(maxAttemptsAllowed = newAttempts)
            repository.updateTeacherConfig(updated)
            try {
                NetworkModule.apiService.updateTeacherConfig(oaId, updated)
            } catch (_: Exception) {
            }
        }
    }

    fun toggleAssignment(oaId: String, currentAssigned: Boolean) {
        viewModelScope.launch {
            val current = _teacherConfigs.value.find { it.oaId == oaId }
                ?: TeacherConfigEntity(oaId = oaId, isAssignedToStudents = !currentAssigned)
            val updated = current.copy(isAssignedToStudents = !currentAssigned)
            repository.updateTeacherConfig(updated)
            try {
                NetworkModule.apiService.updateTeacherConfig(oaId, updated)
            } catch (_: Exception) {
            }
        }
    }

    fun validatePedagogicalReport(reportId: String, teacherName: String) {
        viewModelScope.launch {
            repository.validateReport(reportId, teacherName)
            try {
                NetworkModule.apiService.validateReport(
                    reportId = reportId,
                    body = mapOf("teacherName" to teacherName)
                )
            } catch (_: Exception) {
            }
        }
    }

    fun attachFileToTest(testId: String, fileName: String, localPath: String) {
        val updatedAll = allTests.value.map { item ->
            if (item.id == testId) {
                item.copy(
                    attachedFileName = fileName,
                    attachedFilePath = localPath
                )
            } else {
                item
            }
        }
        allTests.value = updatedAll

        val currentSubjectId = _selectedSubject.value?.id
        if (currentSubjectId != null) {
            _subjectTests.value = updatedAll.filter { it.subjectId == currentSubjectId }
        }
    }

    fun removeFileFromTest(testId: String) {
        val updatedAll = allTests.value.map { item ->
            if (item.id == testId) {
                item.copy(
                    attachedFileName = null,
                    attachedFilePath = null
                )
            } else {
                item
            }
        }
        allTests.value = updatedAll

        val currentSubjectId = _selectedSubject.value?.id
        if (currentSubjectId != null) {
            _subjectTests.value = updatedAll.filter { it.subjectId == currentSubjectId }
        }
    }
}