package com.example.proyectoappsmobiles.ui.docente

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyectoappsmobiles.data.local.entity.ActivityQuestionEntity
import com.example.proyectoappsmobiles.data.local.entity.OaEntity
import com.example.proyectoappsmobiles.data.local.entity.PedagogicalReportEntity
import com.example.proyectoappsmobiles.data.local.entity.SubjectEntity
import com.example.proyectoappsmobiles.data.local.entity.SubjectTestEntity
import com.example.proyectoappsmobiles.data.local.entity.TeacherConfigEntity
import com.example.proyectoappsmobiles.data.local.entity.UserEntity
import com.example.proyectoappsmobiles.data.model.TestApprovalStatus
import com.example.proyectoappsmobiles.data.remote.NetworkModule
import com.example.proyectoappsmobiles.data.repository.AppRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.util.UUID

data class SubjectTestItem(
    val id: String,
    val subjectId: String,
    val oaId: String = "",
    val title: String,
    val description: String,
    val isPublished: Boolean = false,
    val approvalStatus: TestApprovalStatus = TestApprovalStatus.PENDIENTE,
    val attachedFileName: String? = null,
    val attachedFilePath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class DraftQuestion(
    val id: String = UUID.randomUUID().toString(),
    val questionText: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctAnswerIndex: Int,
    val difficulty: String = "Medio",
    val isFinalTest: Boolean = true,
    val isExisting: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class DocenteViewModel(private val repository: AppRepository) : ViewModel() {

    private val _currentTeacher = MutableStateFlow<UserEntity?>(null)
    val currentTeacher: StateFlow<UserEntity?> = _currentTeacher.asStateFlow()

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

    private val _subjectTests = MutableStateFlow<List<SubjectTestItem>>(emptyList())
    val subjectTests: StateFlow<List<SubjectTestItem>> = _subjectTests.asStateFlow()

    private val _oaQuestions = MutableStateFlow<List<ActivityQuestionEntity>>(emptyList())
    val oaQuestions: StateFlow<List<ActivityQuestionEntity>> = _oaQuestions.asStateFlow()

    private var subjectDataJob: Job? = null
    private var subjectTestsJob: Job? = null
    private var subjectReportsJob: Job? = null
    private var subjectQuestionsJob: Job? = null
    private var defaultsSeeded = false

    init {
        viewModelScope.launch {
            repository.getAllSubjects().collect { list ->
                if (list.isNotEmpty()) {
                    _subjects.value = list
                    if (!defaultsSeeded) {
                        defaultsSeeded = true
                        ensureDefaultTests(list)
                    }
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
        loadCurrentTeacher()
    }

    fun loadCurrentTeacher() {
        viewModelScope.launch {
            val uid = repository.getCurrentFirebaseUserId()
            val user = (uid?.let { repository.getUserById(it) }) ?: repository.getUserById("doc_01")
            if (user != null) {
                _currentTeacher.value = user
            }
        }
    }

    fun refreshFromBackend() {
        viewModelScope.launch {
            try {
                val remoteSubjects = NetworkModule.apiService.getSubjects()
                if (remoteSubjects.isNotEmpty()) {
                    _subjects.value = remoteSubjects

                    val remoteTests = remoteSubjects.flatMap { subject ->
                        try {
                            NetworkModule.apiService.getTestsBySubject(subject.id)
                        } catch (_: Exception) {
                            emptyList()
                        }
                    }
                    if (remoteTests.isNotEmpty()) {
                        repository.saveSubjectTests(remoteTests.map { it.toEntity() })
                    }
                }

                val remoteConfigs = NetworkModule.apiService.getTeacherConfigs()
                if (remoteConfigs.isNotEmpty()) {
                    _teacherConfigs.value = remoteConfigs
                }
            } catch (_: Exception) {
                // Si el backend REST no está disponible, se conservan los datos locales / Firestore
            }
        }
    }

    private suspend fun ensureDefaultTests(subjectList: List<SubjectEntity>) {
        if (subjectList.isEmpty()) return

        val existing = repository.getAllTests().firstOrNull().orEmpty()
        val existingSubjectIds = existing.map { it.subjectId }.toSet()
        val created = mutableListOf<SubjectTestEntity>()

        for (subject in subjectList) {
            if (subject.id !in existingSubjectIds) {
                val now = System.currentTimeMillis()
                created.add(
                    SubjectTestEntity(
                        id = "${subject.id}_test_1",
                        subjectId = subject.id,
                        title = "Prueba 1 • Evaluación Inicial",
                        description = "Revisa los contenidos base de ${subject.title}.",
                        isPublished = false,
                        createdAt = now
                    )
                )
                created.add(
                    SubjectTestEntity(
                        id = "${subject.id}_test_2",
                        subjectId = subject.id,
                        title = "Prueba 2 • Evaluación Intermedia",
                        description = "Aplicación práctica de objetivos de ${subject.title}.",
                        isPublished = false,
                        createdAt = now + 1
                    )
                )
                created.add(
                    SubjectTestEntity(
                        id = "${subject.id}_test_3",
                        subjectId = subject.id,
                        title = "Prueba 3 • Evaluación Final",
                        description = "Evaluación integradora de unidad para ${subject.title}.",
                        isPublished = false,
                        createdAt = now + 2
                    )
                )
            }
        }

        if (created.isNotEmpty()) {
            repository.saveSubjectTests(created)
        }
    }

    fun selectSubject(subject: SubjectEntity) {
        _selectedSubject.value = subject

        subjectTestsJob?.cancel()
        subjectTestsJob = viewModelScope.launch {
            launch {
                repository.syncTestsFromFirebase()
            }
            repository.getTestsForSubject(subject.id).collect { entities ->
                _subjectTests.value = entities.map { it.toUiItem() }
            }
        }

        subjectDataJob?.cancel()
        subjectDataJob = viewModelScope.launch {
            try {
                val remoteTests = NetworkModule.apiService.getTestsBySubject(subject.id)
                if (remoteTests.isNotEmpty()) {
                    repository.saveSubjectTests(remoteTests.map { it.toEntity() })
                }
            } catch (_: Exception) {
                // Mantiene las pruebas cargadas en Room / Firestore
            }

            combine(
                repository.getUnitsForSubject(subject.id),
                repository.getAllOas()
            ) { units, allOas ->
                val unitIds = units.map { it.id }.toSet()
                allOas.filter { it.unitId in unitIds }
            }.collect { filteredOas ->
                _oas.value = filteredOas
            }
        }

        subjectQuestionsJob?.cancel()
        subjectQuestionsJob = viewModelScope.launch {
            _oas.flatMapLatest { oaList ->
                if (oaList.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    combine(oaList.map { repository.getAllQuestionsForOa(it.id) }) { arrays ->
                        arrays.flatMap { it }
                    }
                }
            }.collect { questions ->
                _oaQuestions.value = questions
            }
        }

        subjectReportsJob?.cancel()
        subjectReportsJob = viewModelScope.launch {
            launch {
                repository.syncReportsFromFirebase()
            }
            combine(
                _oas,
                repository.getAllReports()
            ) { filteredOas, allReports ->
                val oaCodes = filteredOas.map { it.code }.toSet()
                allReports.filter { report ->
                    report.subjectTitle.equals(subject.title, ignoreCase = true) ||
                        report.oaCode in oaCodes
                }.sortedByDescending { it.id.substringAfterLast("_").toLongOrNull() ?: 0L }
            }.collect { filteredReports ->
                _reports.value = filteredReports
            }
        }
    }

    fun createEvaluation(
        title: String,
        description: String,
        oaId: String,
        isPublished: Boolean,
        questions: List<DraftQuestion>
    ) {
        val subjectId = _selectedSubject.value?.id ?: return
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return

        val cleanDescription = description.trim().ifEmpty {
            "Evaluación creada por docente para ${_selectedSubject.value?.title ?: "la asignatura"}."
        }
        val testId = "test_${subjectId}_${UUID.randomUUID().toString().take(8)}"

        viewModelScope.launch {
            val newTest = SubjectTestEntity(
                id = testId,
                subjectId = subjectId,
                oaId = oaId,
                title = cleanTitle,
                description = cleanDescription,
                isPublished = isPublished,
                approvalStatus = TestApprovalStatus.PENDIENTE,
                createdAt = System.currentTimeMillis()
            )
            repository.saveSubjectTest(newTest)

            if (oaId.isNotBlank()) {
                questions.forEachIndexed { index, draft ->
                    val questionEntity = ActivityQuestionEntity(
                        id = "q_${subjectId}_${UUID.randomUUID().toString().take(8)}",
                        oaId = oaId,
                        contentId = testId,
                        title = "$cleanTitle - Pregunta ${index + 1}",
                        questionText = draft.questionText.trim(),
                        optionA = draft.optionA.trim(),
                        optionB = draft.optionB.trim(),
                        optionC = draft.optionC.trim(),
                        optionD = draft.optionD.trim(),
                        correctAnswerIndex = draft.correctAnswerIndex.coerceIn(0, 3),
                        difficulty = draft.difficulty,
                        isFinalTest = draft.isFinalTest
                    )
                    repository.saveActivityQuestion(questionEntity)
                }
            }
        }
    }

    fun updateEvaluation(
        testId: String,
        title: String,
        description: String,
        oaId: String,
        isPublished: Boolean,
        questions: List<DraftQuestion>
    ) {
        val current = _subjectTests.value.find { it.id == testId } ?: return
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return

        val cleanDescription = description.trim().ifEmpty {
            current.description
        }

        viewModelScope.launch {
            val updatedTest = SubjectTestEntity(
                id = current.id,
                subjectId = current.subjectId,
                oaId = oaId,
                title = cleanTitle,
                description = cleanDescription,
                isPublished = isPublished,
                approvalStatus = TestApprovalStatus.PENDIENTE,
                attachedFileName = current.attachedFileName,
                attachedFilePath = current.attachedFilePath,
                createdAt = current.createdAt
            )
            repository.saveSubjectTest(updatedTest)

            val previousLinkedQuestions = _oaQuestions.value.filter { it.contentId == testId }
            val previousIds = previousLinkedQuestions.map { it.id }.toSet()
            val keptIds = questions.filter { it.isExisting }.map { it.id }.toSet()

            (previousIds - keptIds).forEach { removedId ->
                repository.deleteActivityQuestion(removedId)
            }

            if (oaId.isNotBlank()) {
                questions.forEachIndexed { index, draft ->
                    val questionId = if (draft.isExisting && draft.id.isNotBlank()) {
                        draft.id
                    } else {
                        "q_${current.subjectId}_${UUID.randomUUID().toString().take(8)}"
                    }
                    val questionEntity = ActivityQuestionEntity(
                        id = questionId,
                        oaId = oaId,
                        contentId = testId,
                        title = "$cleanTitle - Pregunta ${index + 1}",
                        questionText = draft.questionText.trim(),
                        optionA = draft.optionA.trim(),
                        optionB = draft.optionB.trim(),
                        optionC = draft.optionC.trim(),
                        optionD = draft.optionD.trim(),
                        correctAnswerIndex = draft.correctAnswerIndex.coerceIn(0, 3),
                        difficulty = draft.difficulty,
                        isFinalTest = draft.isFinalTest
                    )
                    repository.saveActivityQuestion(questionEntity)
                }
            }
        }
    }

    fun deleteEvaluation(testId: String) {
        viewModelScope.launch {
            repository.deleteSubjectTest(testId)
        }
    }

    fun addQuestionToOa(
        oaId: String,
        title: String,
        questionText: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        correctAnswerIndex: Int,
        difficulty: String,
        isFinalTest: Boolean
    ) {
        val subjectId = _selectedSubject.value?.id ?: "gen"
        if (oaId.isBlank() || questionText.isBlank()) return

        viewModelScope.launch {
            val entity = ActivityQuestionEntity(
                id = "q_${subjectId}_${UUID.randomUUID().toString().take(8)}",
                oaId = oaId,
                contentId = "",
                title = title.trim().ifEmpty {
                    if (isFinalTest) "Pregunta de Prueba Final" else "Actividad de Práctica"
                },
                questionText = questionText.trim(),
                optionA = optionA.trim(),
                optionB = optionB.trim(),
                optionC = optionC.trim(),
                optionD = optionD.trim(),
                correctAnswerIndex = correctAnswerIndex.coerceIn(0, 3),
                difficulty = difficulty,
                isFinalTest = isFinalTest
            )
            repository.saveActivityQuestion(entity)
        }
    }

    fun updateQuestion(question: ActivityQuestionEntity) {
        if (question.oaId.isBlank() || question.questionText.isBlank()) return
        viewModelScope.launch {
            repository.saveActivityQuestion(question)
        }
    }

    fun deleteQuestion(questionId: String) {
        viewModelScope.launch {
            repository.deleteActivityQuestion(questionId)
        }
    }

    fun toggleTestPublished(testId: String, publish: Boolean) {
        val current = _subjectTests.value.find { it.id == testId } ?: return
        val updated = current.copy(
            isPublished = publish,
            approvalStatus = if (publish) TestApprovalStatus.PENDIENTE else current.approvalStatus
        )

        viewModelScope.launch {
            repository.saveSubjectTest(updated.toEntity())
            try {
                NetworkModule.apiService.toggleTestPublish(
                    testId = testId,
                    body = mapOf("isPublished" to publish)
                )
            } catch (_: Exception) {
                // Mantiene el estado actualizado en Room/Firestore si no hay backend REST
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

    fun toggleOaEnabled(oa: OaEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.setOaEnabled(oa, enabled)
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

    fun updatePedagogicalReport(report: PedagogicalReportEntity) {
        viewModelScope.launch {
            repository.updatePedagogicalReport(report)
        }
    }

    fun deletePedagogicalReport(reportId: String) {
        viewModelScope.launch {
            repository.deletePedagogicalReport(reportId)
        }
    }

    fun attachFileToTest(testId: String, fileName: String, localPath: String) {
        val current = _subjectTests.value.find { it.id == testId } ?: return
        val updated = current.copy(
            attachedFileName = fileName,
            attachedFilePath = localPath,
            approvalStatus = if (current.isPublished) TestApprovalStatus.PENDIENTE else current.approvalStatus
        )
        viewModelScope.launch {
            repository.saveSubjectTest(updated.toEntity())
        }
    }

    fun removeFileFromTest(testId: String) {
        val current = _subjectTests.value.find { it.id == testId } ?: return
        val updated = current.copy(
            attachedFileName = null,
            attachedFilePath = null,
            approvalStatus = if (current.isPublished) TestApprovalStatus.PENDIENTE else current.approvalStatus
        )
        viewModelScope.launch {
            repository.saveSubjectTest(updated.toEntity())
        }
    }

    private fun SubjectTestEntity.toUiItem(): SubjectTestItem = SubjectTestItem(
        id = id,
        subjectId = subjectId,
        oaId = oaId,
        title = title,
        description = description,
        isPublished = isPublished,
        approvalStatus = approvalStatus,
        attachedFileName = attachedFileName,
        attachedFilePath = attachedFilePath,
        createdAt = createdAt
    )

    private fun SubjectTestItem.toEntity(): SubjectTestEntity = SubjectTestEntity(
        id = id,
        subjectId = subjectId,
        oaId = oaId,
        title = title,
        description = description,
        isPublished = isPublished,
        approvalStatus = approvalStatus,
        attachedFileName = attachedFileName,
        attachedFilePath = attachedFilePath,
        createdAt = createdAt
    )
}
