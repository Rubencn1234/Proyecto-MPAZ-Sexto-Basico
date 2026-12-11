package com.example.proyectoappsmobiles.ui.estudiante

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyectoappsmobiles.data.local.entity.ActivityQuestionEntity
import com.example.proyectoappsmobiles.data.local.entity.ContentEntity
import com.example.proyectoappsmobiles.data.local.entity.OaEntity
import com.example.proyectoappsmobiles.data.local.entity.PedagogicalReportEntity
import com.example.proyectoappsmobiles.data.local.entity.StudentProgressEntity
import com.example.proyectoappsmobiles.data.local.entity.SubjectEntity
import com.example.proyectoappsmobiles.data.local.entity.SubjectTestEntity
import com.example.proyectoappsmobiles.data.local.entity.TeacherConfigEntity
import com.example.proyectoappsmobiles.data.local.entity.UnitEntity
import com.example.proyectoappsmobiles.data.local.entity.UserEntity
import com.example.proyectoappsmobiles.data.model.ContentStatus
import com.example.proyectoappsmobiles.data.model.TestApprovalStatus
import com.example.proyectoappsmobiles.data.model.UserRole
import com.example.proyectoappsmobiles.data.repository.AppRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class EstudianteViewModel(private val repository: AppRepository) : ViewModel() {

    private val _studentUser = MutableStateFlow<UserEntity?>(null)
    val studentUser: StateFlow<UserEntity?> = _studentUser.asStateFlow()

    private val _subjects = MutableStateFlow<List<SubjectEntity>>(emptyList())
    val subjects: StateFlow<List<SubjectEntity>> = _subjects.asStateFlow()

    private val _selectedSubject = MutableStateFlow<SubjectEntity?>(null)
    val selectedSubject: StateFlow<SubjectEntity?> = _selectedSubject.asStateFlow()

    private val _units = MutableStateFlow<List<UnitEntity>>(emptyList())
    val units: StateFlow<List<UnitEntity>> = _units.asStateFlow()

    private val _oas = MutableStateFlow<List<OaEntity>>(emptyList())
    val oas: StateFlow<List<OaEntity>> = _oas.asStateFlow()

    private val _selectedOa = MutableStateFlow<OaEntity?>(null)
    val selectedOa: StateFlow<OaEntity?> = _selectedOa.asStateFlow()

    private val _contents = MutableStateFlow<List<ContentEntity>>(emptyList())
    val contents: StateFlow<List<ContentEntity>> = _contents.asStateFlow()

    private val _allOaQuestions = MutableStateFlow<List<ActivityQuestionEntity>>(emptyList())
    val allOaQuestions: StateFlow<List<ActivityQuestionEntity>> = _allOaQuestions.asStateFlow()

    private val _practiceQuestions = MutableStateFlow<List<ActivityQuestionEntity>>(emptyList())
    val practiceQuestions: StateFlow<List<ActivityQuestionEntity>> = _practiceQuestions.asStateFlow()

    private val _finalQuestions = MutableStateFlow<List<ActivityQuestionEntity>>(emptyList())
    val finalQuestions: StateFlow<List<ActivityQuestionEntity>> = _finalQuestions.asStateFlow()

    private val _publishedTests = MutableStateFlow<List<SubjectTestEntity>>(emptyList())
    val publishedTests: StateFlow<List<SubjectTestEntity>> = _publishedTests.asStateFlow()

    private val _selectedTest = MutableStateFlow<SubjectTestEntity?>(null)
    val selectedTest: StateFlow<SubjectTestEntity?> = _selectedTest.asStateFlow()

    private val _teacherConfig = MutableStateFlow<TeacherConfigEntity?>(null)
    val teacherConfig: StateFlow<TeacherConfigEntity?> = _teacherConfig.asStateFlow()

    private val _progress = MutableStateFlow<StudentProgressEntity?>(null)
    val progress: StateFlow<StudentProgressEntity?> = _progress.asStateFlow()

    private var subjectUnitsJob: Job? = null
    private var subjectTestsJob: Job? = null
    private var unitOasJob: Job? = null
    private var oaContentsJob: Job? = null
    private var oaQuestionsJob: Job? = null
    private var oaConfigJob: Job? = null
    private var oaProgressJob: Job? = null

    fun loadStudent(studentId: String) {
        viewModelScope.launch {
            val user = repository.getUserById(studentId)
                ?: repository.getCurrentFirebaseUserId()?.let { repository.getUserById(it) }
            if (user != null) {
                _studentUser.value = user
            }
        }
        viewModelScope.launch {
            repository.getAllSubjects().collect { list ->
                _subjects.value = list
            }
        }
    }

    fun selectSubject(subject: SubjectEntity) {
        _selectedSubject.value = subject
        _selectedOa.value = null
        _selectedTest.value = null

        subjectUnitsJob?.cancel()
        subjectUnitsJob = viewModelScope.launch {
            repository.getUnitsForSubject(subject.id).collect { unitList ->
                _units.value = unitList
                val firstUnit = unitList.firstOrNull()
                if (firstUnit != null) {
                    loadOasForUnit(firstUnit.id)
                }
            }
        }

        subjectTestsJob?.cancel()
        subjectTestsJob = viewModelScope.launch {
            launch {
                repository.syncTestsFromFirebase()
            }
            combine(
                repository.getTestsForSubject(subject.id),
                _selectedOa
            ) { tests, currentOa ->
                tests.filter { test ->
                    test.isPublished &&
                        test.approvalStatus == TestApprovalStatus.APROBADA &&
                        (test.oaId.isBlank() || currentOa == null || test.oaId == currentOa.id)
                }
            }.collect { filtered ->
                _publishedTests.value = filtered
            }
        }
    }

    fun loadOasForUnit(unitId: String) {
        unitOasJob?.cancel()
        unitOasJob = viewModelScope.launch {
            repository.getOasForUnit(unitId).collect { oaList ->
                _oas.value = oaList
                val currentSelectedId = _selectedOa.value?.id
                val targetOa = oaList.find { it.id == currentSelectedId }
                    ?: oaList.firstOrNull { it.isEnabled }
                    ?: oaList.firstOrNull()
                if (targetOa != null) {
                    val oaChanged = targetOa.id != currentSelectedId
                    _selectedOa.value = targetOa
                    if (oaChanged) {
                        loadOaDetails(targetOa.id)
                    }
                } else {
                    _selectedOa.value = null
                }
            }
        }
    }

    fun selectOa(oa: OaEntity) {
        if (_selectedOa.value?.id == oa.id) return
        _selectedOa.value = oa
        _selectedTest.value = null
        loadOaDetails(oa.id)
    }

    fun selectTest(test: SubjectTestEntity) {
        _selectedTest.value = test
        if (test.oaId.isNotBlank() && _selectedOa.value?.id != test.oaId) {
            val matchingOa = _oas.value.find { it.id == test.oaId }
            if (matchingOa != null) {
                _selectedOa.value = matchingOa
            }
            loadOaDetails(test.oaId)
        }
    }

    fun clearSelectedTest() {
        _selectedTest.value = null
    }

    fun loadOaDetails(oaId: String) {
        val studentId = _studentUser.value?.id
            ?: repository.getCurrentFirebaseUserId()
            ?: "est_01"

        oaContentsJob?.cancel()
        oaContentsJob = viewModelScope.launch {
            repository.getContentsForOa(oaId).collect { contentList ->
                // Filter only Published contents for students
                _contents.value = contentList.filter { it.status == ContentStatus.PUBLICADO }
            }
        }

        oaQuestionsJob?.cancel()
        oaQuestionsJob = viewModelScope.launch {
            repository.getAllQuestionsForOa(oaId).collect { qList ->
                _allOaQuestions.value = qList
                _practiceQuestions.value = qList.filter { !it.isFinalTest }
                _finalQuestions.value = qList.filter { it.isFinalTest }
            }
        }

        oaConfigJob?.cancel()
        oaConfigJob = viewModelScope.launch {
            repository.getTeacherConfigForOa(oaId).collect { cfg ->
                _teacherConfig.value = cfg
            }
        }

        oaProgressJob?.cancel()
        oaProgressJob = viewModelScope.launch {
            repository.getStudentProgress(studentId, oaId).collect { prog ->
                _progress.value = prog
            }
        }
    }

    private suspend fun resolveStudent(): UserEntity {
        _studentUser.value?.let { return it }
        val uid = repository.getCurrentFirebaseUserId() ?: "est_01"
        val loaded = repository.getUserById(uid) ?: repository.getUserById("est_01")
        if (loaded != null) {
            _studentUser.value = loaded
            return loaded
        }
        return UserEntity(
            id = uid,
            email = "",
            name = "Estudiante",
            role = UserRole.ESTUDIANTE,
            courseName = "6.º Básico A"
        )
    }

    fun submitFinalTest(
        oaId: String,
        selectedAnswers: Map<String, Int>,
        questions: List<ActivityQuestionEntity>,
        evaluationTitle: String? = null,
        onComplete: (StudentProgressEntity) -> Unit
    ) {
        val effectiveOaId = oaId.ifBlank { _selectedOa.value?.id ?: "" }
        if (effectiveOaId.isBlank()) return

        viewModelScope.launch {
            val student = resolveStudent()
            val updated = repository.recordFinalTestRun(
                student = student,
                oaId = effectiveOaId,
                answers = selectedAnswers,
                questions = questions,
                evaluationTitle = evaluationTitle ?: _selectedTest.value?.title
            )
            _progress.value = updated
            onComplete(updated)
        }
    }

    fun submitPracticeOa(
        oaId: String,
        selectedAnswers: Map<String, Int>,
        questions: List<ActivityQuestionEntity>,
        onComplete: (PedagogicalReportEntity?) -> Unit
    ) {
        val effectiveOaId = oaId.ifBlank { _selectedOa.value?.id ?: "" }
        if (effectiveOaId.isBlank()) {
            onComplete(null)
            return
        }

        viewModelScope.launch {
            val student = resolveStudent()
            val report = repository.recordPracticeOaRun(
                student = student,
                oaId = effectiveOaId,
                answers = selectedAnswers,
                questions = questions
            )
            onComplete(report)
        }
    }
}
