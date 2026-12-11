package com.example.proyectoappsmobiles.ui.docente

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.proyectoappsmobiles.data.local.entity.ActivityQuestionEntity
import com.example.proyectoappsmobiles.data.local.entity.OaEntity
import com.example.proyectoappsmobiles.data.local.entity.PedagogicalReportEntity
import com.example.proyectoappsmobiles.data.local.entity.TeacherConfigEntity
import com.example.proyectoappsmobiles.data.model.ReportStatus
import com.example.proyectoappsmobiles.data.model.TestApprovalStatus
import com.example.proyectoappsmobiles.util.copyTestFileToInternalStorage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocenteScreen(
    viewModel: DocenteViewModel,
    onBack: () -> Unit
) {
    val selectedSubject by viewModel.selectedSubject.collectAsState()
    val subjectTests by viewModel.subjectTests.collectAsState()
    val oas by viewModel.oas.collectAsState()
    val oaQuestions by viewModel.oaQuestions.collectAsState()
    val teacherConfigs by viewModel.teacherConfigs.collectAsState()
    val reports by viewModel.reports.collectAsState()
    val currentTeacher by viewModel.currentTeacher.collectAsState()
    val teacherName = currentTeacher?.name ?: "Prof. Roberto Gómez"
    val teacherCourse = currentTeacher?.courseName ?: "6.º Básico A"

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var pendingUploadTestId by remember { mutableStateOf<String?>(null) }
    var showCreateEvaluationDialog by remember { mutableStateOf(false) }
    var editingEvaluation by remember { mutableStateOf<SubjectTestItem?>(null) }
    var addQuestionTargetOa by remember { mutableStateOf<OaEntity?>(null) }
    var editingQuestionTarget by remember { mutableStateOf<Pair<OaEntity, ActivityQuestionEntity>?>(null) }
    var editingReport by remember { mutableStateOf<PedagogicalReportEntity?>(null) }
    var deletingReport by remember { mutableStateOf<PedagogicalReportEntity?>(null) }

    val context = LocalContext.current
    val subjectTitle = selectedSubject?.title ?: "Asignatura"

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val targetTestId = pendingUploadTestId
        pendingUploadTestId = null

        if (uri != null && targetTestId != null) {
            val picked = copyTestFileToInternalStorage(context, uri)
            if (picked != null) {
                viewModel.attachFileToTest(
                    testId = targetTestId,
                    fileName = picked.fileName,
                    localPath = picked.localPath
                )
                Toast.makeText(
                    context,
                    "Archivo adjuntado: ${picked.fileName}",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    context,
                    "No se pudo leer el archivo seleccionado",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(text = subjectTitle, fontWeight = FontWeight.Bold)
                            Text(
                                text = "$teacherName • $teacherCourse",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )

                TabRow(selectedTabIndex = selectedTabIndex) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        text = { Text("Evaluaciones & OA") },
                        icon = {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = null,
                                tint = if (selectedTabIndex == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        text = { Text("Informes Pedagógicos (${reports.size})") },
                        icon = {
                            Icon(
                                Icons.Default.AssignmentTurnedIn,
                                contentDescription = null,
                                tint = if (selectedTabIndex == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }
            }
        },
        floatingActionButton = {
            if (selectedTabIndex == 0) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateEvaluationDialog = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Crear Evaluación") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            when (selectedTabIndex) {
                0 -> OaAssignmentTab(
                    subjectTitle = subjectTitle,
                    tests = subjectTests,
                    oas = oas,
                    oaQuestions = oaQuestions,
                    teacherConfigs = teacherConfigs,
                    onOpenCreateEvaluation = { showCreateEvaluationDialog = true },
                    onEditTest = { testItem -> editingEvaluation = testItem },
                    onTogglePublishTest = { testId, publish ->
                        viewModel.toggleTestPublished(testId, publish)
                        Toast.makeText(
                            context,
                            if (publish) {
                                "Evaluación enviada a Jefatura UTP para su aprobación"
                            } else {
                                "Evaluación marcada como no publicada"
                            },
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onDeleteTest = { testId ->
                        viewModel.deleteEvaluation(testId)
                        Toast.makeText(context, "Evaluación eliminada", Toast.LENGTH_SHORT).show()
                    },
                    onPickFileForTest = { testId ->
                        pendingUploadTestId = testId
                        filePickerLauncher.launch(
                            arrayOf(
                                "application/pdf",
                                "application/msword",
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "image/*"
                            )
                        )
                    },
                    onRemoveFileFromTest = { testId ->
                        viewModel.removeFileFromTest(testId)
                        Toast.makeText(context, "Archivo quitado de la evaluación", Toast.LENGTH_SHORT).show()
                    },
                    onUpdateAttempts = { oaId, attempts -> viewModel.updateMaxAttempts(oaId, attempts) },
                    onToggleAssign = { oaId, assigned -> viewModel.toggleAssignment(oaId, assigned) },
                    onToggleOaEnabled = { oa, enabled ->
                        viewModel.toggleOaEnabled(oa, enabled)
                        Toast.makeText(
                            context,
                            if (enabled) "${oa.code} habilitado" else "${oa.code} deshabilitado",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onAddQuestionForOa = { oa -> addQuestionTargetOa = oa },
                    onEditQuestion = { oa, question -> editingQuestionTarget = oa to question },
                    onDeleteQuestion = { questionId ->
                        viewModel.deleteQuestion(questionId)
                        Toast.makeText(context, "Pregunta eliminada", Toast.LENGTH_SHORT).show()
                    }
                )

                1 -> ReportsTab(
                    reports = reports,
                    onValidateReport = { reportId ->
                        viewModel.validatePedagogicalReport(reportId, teacherName)
                        Toast.makeText(context, "Informe validado manualmente por el docente", Toast.LENGTH_SHORT).show()
                    },
                    onEditReport = { report -> editingReport = report },
                    onDeleteReport = { report -> deletingReport = report },
                    onDownloadReport = {
                        Toast.makeText(context, "Informe descargado en formato texto/PDF local", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }

    if (showCreateEvaluationDialog || editingEvaluation != null) {
        val targetTest = editingEvaluation
        val linkedQuestions = if (targetTest != null) {
            oaQuestions.filter { it.contentId == targetTest.id }
        } else {
            emptyList()
        }
        EvaluationEditorDialog(
            subjectTitle = subjectTitle,
            oas = oas,
            existingTest = targetTest,
            existingQuestions = linkedQuestions,
            onDismiss = {
                showCreateEvaluationDialog = false
                editingEvaluation = null
            },
            onSaveEvaluation = { title, description, oaId, isPublished, questions ->
                if (targetTest == null) {
                    viewModel.createEvaluation(
                        title = title,
                        description = description,
                        oaId = oaId,
                        isPublished = isPublished,
                        questions = questions
                    )
                    showCreateEvaluationDialog = false
                    Toast.makeText(
                        context,
                        if (isPublished) {
                            "Evaluación \"$title\" enviada a revisión UTP (${questions.size} pregunta${if (questions.size == 1) "" else "s"})"
                        } else {
                            "Evaluación \"$title\" creada como borrador (${questions.size} pregunta${if (questions.size == 1) "" else "s"})"
                        },
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    viewModel.updateEvaluation(
                        testId = targetTest.id,
                        title = title,
                        description = description,
                        oaId = oaId,
                        isPublished = isPublished,
                        questions = questions
                    )
                    editingEvaluation = null
                    Toast.makeText(
                        context,
                        if (isPublished) {
                            "Evaluación \"$title\" actualizada y enviada a revisión UTP"
                        } else {
                            "Evaluación \"$title\" actualizada"
                        },
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    addQuestionTargetOa?.let { targetOa ->
        QuestionEditorDialog(
            oa = targetOa,
            existingQuestion = null,
            onDismiss = { addQuestionTargetOa = null },
            onSaveQuestion = { title, questionText, optA, optB, optC, optD, correctIdx, difficulty, isFinalTest ->
                viewModel.addQuestionToOa(
                    oaId = targetOa.id,
                    title = title,
                    questionText = questionText,
                    optionA = optA,
                    optionB = optB,
                    optionC = optC,
                    optionD = optD,
                    correctAnswerIndex = correctIdx,
                    difficulty = difficulty,
                    isFinalTest = isFinalTest
                )
                addQuestionTargetOa = null
                Toast.makeText(context, "Pregunta agregada a ${targetOa.code}", Toast.LENGTH_SHORT).show()
            }
        )
    }

    editingQuestionTarget?.let { (targetOa, targetQuestion) ->
        QuestionEditorDialog(
            oa = targetOa,
            existingQuestion = targetQuestion,
            onDismiss = { editingQuestionTarget = null },
            onSaveQuestion = { title, questionText, optA, optB, optC, optD, correctIdx, difficulty, isFinalTest ->
                viewModel.updateQuestion(
                    targetQuestion.copy(
                        title = title.trim().ifEmpty { targetQuestion.title },
                        questionText = questionText.trim(),
                        optionA = optA.trim(),
                        optionB = optB.trim(),
                        optionC = optC.trim(),
                        optionD = optD.trim(),
                        correctAnswerIndex = correctIdx.coerceIn(0, 3),
                        difficulty = difficulty,
                        isFinalTest = isFinalTest
                    )
                )
                editingQuestionTarget = null
                Toast.makeText(context, "Pregunta actualizada en ${targetOa.code}", Toast.LENGTH_SHORT).show()
            }
        )
    }

    editingReport?.let { targetReport ->
        ReportEditorDialog(
            report = targetReport,
            onDismiss = { editingReport = null },
            onSaveReport = { updatedReport ->
                viewModel.updatePedagogicalReport(updatedReport)
                editingReport = null
                Toast.makeText(context, "Informe pedagógico actualizado", Toast.LENGTH_SHORT).show()
            }
        )
    }

    deletingReport?.let { targetReport ->
        AlertDialog(
            onDismissRequest = { deletingReport = null },
            title = { Text("Eliminar Informe Pedagógico") },
            text = {
                Text("¿Seguro que deseas eliminar el informe de ${targetReport.studentFictionalName} (${targetReport.oaCode})? Esta acción no se puede deshacer.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePedagogicalReport(targetReport.id)
                        deletingReport = null
                        Toast.makeText(context, "Informe pedagógico eliminado", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingReport = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun OaAssignmentTab(
    subjectTitle: String,
    tests: List<SubjectTestItem>,
    oas: List<OaEntity>,
    oaQuestions: List<ActivityQuestionEntity>,
    teacherConfigs: List<TeacherConfigEntity>,
    onOpenCreateEvaluation: () -> Unit,
    onEditTest: (SubjectTestItem) -> Unit,
    onTogglePublishTest: (String, Boolean) -> Unit,
    onDeleteTest: (String) -> Unit,
    onPickFileForTest: (String) -> Unit,
    onRemoveFileFromTest: (String) -> Unit,
    onUpdateAttempts: (String, Int) -> Unit,
    onToggleAssign: (String, Boolean) -> Unit,
    onToggleOaEnabled: (OaEntity, Boolean) -> Unit,
    onAddQuestionForOa: (OaEntity) -> Unit,
    onEditQuestion: (OaEntity, ActivityQuestionEntity) -> Unit,
    onDeleteQuestion: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "$subjectTitle • 6.º Básico A",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Crea nuevas evaluaciones con preguntas o archivos adjuntos, publícalas para tus estudiantes y define intentos por OA.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Evaluaciones de la Asignatura (${tests.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(onClick = onOpenCreateEvaluation) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Nueva", fontWeight = FontWeight.Bold)
                }
            }
        }

        items(tests, key = { it.id }) { testItem ->
            val linkedOaCode = oas.find { it.id == testItem.oaId }?.code
            val linkedQuestionCount = oaQuestions.count { it.contentId == testItem.id }
            SubjectTestPublishCard(
                testItem = testItem,
                linkedOaCode = linkedOaCode,
                questionCount = linkedQuestionCount,
                onEdit = { onEditTest(testItem) },
                onTogglePublish = { publish -> onTogglePublishTest(testItem.id, publish) },
                onDelete = { onDeleteTest(testItem.id) },
                onPickFile = { onPickFileForTest(testItem.id) },
                onRemoveFile = { onRemoveFileFromTest(testItem.id) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Objetivos de Aprendizaje, Preguntas e Intentos",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        items(oas, key = { it.id }) { oa ->
            val config = teacherConfigs.find { it.oaId == oa.id }
                ?: TeacherConfigEntity(oaId = oa.id, maxAttemptsAllowed = 3, isAssignedToStudents = true)
            val questionsForThisOa = oaQuestions.filter { it.oaId == oa.id }

            OaConfigCard(
                oa = oa,
                config = config,
                questions = questionsForThisOa,
                onUpdateAttempts = { newAttempts -> onUpdateAttempts(oa.id, newAttempts) },
                onToggleAssign = { assigned -> onToggleAssign(oa.id, assigned) },
                onToggleOaEnabled = { enabled -> onToggleOaEnabled(oa, enabled) },
                onAddQuestion = { onAddQuestionForOa(oa) },
                onEditQuestion = { question -> onEditQuestion(oa, question) },
                onDeleteQuestion = onDeleteQuestion
            )
        }
    }
}

@Composable
private fun SubjectTestPublishCard(
    testItem: SubjectTestItem,
    linkedOaCode: String?,
    questionCount: Int,
    onEdit: () -> Unit,
    onTogglePublish: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onPickFile: () -> Unit,
    onRemoveFile: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (badgeBg, badgeFg, badgeText) = when {
                    !testItem.isPublished -> Triple(
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                        "No publicada"
                    )
                    testItem.approvalStatus == TestApprovalStatus.APROBADA -> Triple(
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.onSecondaryContainer,
                        "Aprobada UTP"
                    )
                    testItem.approvalStatus == TestApprovalStatus.RECHAZADA -> Triple(
                        MaterialTheme.colorScheme.errorContainer,
                        MaterialTheme.colorScheme.onErrorContainer,
                        "Rechazada UTP"
                    )
                    else -> Triple(
                        MaterialTheme.colorScheme.tertiaryContainer,
                        MaterialTheme.colorScheme.onTertiaryContainer,
                        "Pendiente UTP"
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Quiz,
                                contentDescription = null,
                                tint = badgeFg
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = badgeFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!linkedOaCode.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = linkedOaCode,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = testItem.isPublished,
                        onCheckedChange = onTogglePublish
                    )
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Eliminar evaluación",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = testItem.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = testItem.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (testItem.isPublished && testItem.approvalStatus != TestApprovalStatus.APROBADA) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (testItem.approvalStatus == TestApprovalStatus.RECHAZADA) {
                        "Rechazada por Jefatura UTP. Edítala para enviarla nuevamente a aprobación."
                    } else {
                        "Esperando aprobación de Jefatura UTP para ser visible a los estudiantes."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (testItem.approvalStatus == TestApprovalStatus.RECHAZADA) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.tertiary
                    }
                )
            }

            if (questionCount > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "$questionCount pregunta${if (questionCount == 1) "" else "s"} asociada${if (questionCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (testItem.attachedFileName != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = testItem.attachedFileName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = onRemoveFile) {
                            Text(
                                text = "Quitar",
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Editar",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onPickFile,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.UploadFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (testItem.attachedFileName != null) "Archivo" else "Subir archivo",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun OaConfigCard(
    oa: OaEntity,
    config: TeacherConfigEntity,
    questions: List<ActivityQuestionEntity>,
    onUpdateAttempts: (Int) -> Unit,
    onToggleAssign: (Boolean) -> Unit,
    onToggleOaEnabled: (Boolean) -> Unit,
    onAddQuestion: () -> Unit,
    onEditQuestion: (ActivityQuestionEntity) -> Unit,
    onDeleteQuestion: (String) -> Unit
) {
    var showQuestions by remember { mutableStateOf(false) }
    val finalCount = questions.count { it.isFinalTest }
    val practiceCount = questions.count { !it.isFinalTest }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = oa.code,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Surface(
                        color = if (oa.isEnabled) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (oa.isEnabled) "Habilitado" else "Deshabilitado",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (oa.isEnabled) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (config.isAssignedToStudents) "Asignado" else "Oculto",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = config.isAssignedToStudents,
                        onCheckedChange = onToggleAssign
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = oa.description,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                color = if (oa.isEnabled) {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                } else {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (oa.isEnabled) "OA Habilitado" else "OA Deshabilitado",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (oa.isEnabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            }
                        )
                        Text(
                            text = if (oa.isEnabled) {
                                "Disponible para estudiantes (sincronizado con UTP)"
                            } else {
                                "Bloqueado para estudiantes hasta volver a habilitarlo"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (oa.isEnabled) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            }
                        )
                    }
                    Switch(
                        checked = oa.isEnabled,
                        onCheckedChange = onToggleOaEnabled
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Límite de Intentos para la Prueba Final:",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (1..5).forEach { attemptCount ->
                    FilterChip(
                        selected = config.maxAttemptsAllowed == attemptCount,
                        onClick = { onUpdateAttempts(attemptCount) },
                        label = { Text("$attemptCount") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Banco de Preguntas (${questions.size})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$finalCount Prueba Final • $practiceCount Práctica",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onAddQuestion) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pregunta")
                    }
                    if (questions.isNotEmpty()) {
                        IconButton(onClick = { showQuestions = !showQuestions }) {
                            Icon(
                                imageVector = if (showQuestions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (showQuestions) "Ocultar preguntas" else "Ver preguntas"
                            )
                        }
                    }
                }
            }

            if (showQuestions && questions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    questions.forEach { q ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${if (q.isFinalTest) "Prueba Final" else "Práctica"} • ${q.difficulty}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = q.questionText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val correctLetter = listOf("A", "B", "C", "D")
                                        .getOrElse(q.correctAnswerIndex) { "A" }
                                    Text(
                                        text = "Correcta: $correctLetter",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onEditQuestion(q) }) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Editar pregunta",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { onDeleteQuestion(q.id) }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Eliminar pregunta",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EvaluationEditorDialog(
    subjectTitle: String,
    oas: List<OaEntity>,
    existingTest: SubjectTestItem?,
    existingQuestions: List<ActivityQuestionEntity>,
    onDismiss: () -> Unit,
    onSaveEvaluation: (
        title: String,
        description: String,
        oaId: String,
        isPublished: Boolean,
        questions: List<DraftQuestion>
    ) -> Unit
) {
    val isEditing = existingTest != null
    var title by remember(existingTest?.id) { mutableStateOf(existingTest?.title ?: "") }
    var description by remember(existingTest?.id) { mutableStateOf(existingTest?.description ?: "") }
    var selectedOaId by remember(existingTest?.id, oas) {
        mutableStateOf(
            existingTest?.oaId?.takeIf { it.isNotBlank() } ?: oas.firstOrNull()?.id ?: ""
        )
    }
    var isPublished by remember(existingTest?.id) {
        mutableStateOf(existingTest?.isPublished ?: true)
    }

    val draftQuestions = remember(existingTest?.id, existingQuestions) {
        mutableStateListOf<DraftQuestion>().apply {
            addAll(
                existingQuestions.map { q ->
                    DraftQuestion(
                        id = q.id,
                        questionText = q.questionText,
                        optionA = q.optionA,
                        optionB = q.optionB,
                        optionC = q.optionC,
                        optionD = q.optionD,
                        correctAnswerIndex = q.correctAnswerIndex,
                        difficulty = q.difficulty,
                        isFinalTest = q.isFinalTest,
                        isExisting = true
                    )
                }
            )
        }
    }

    // Question builder / editor fields
    var editingDraftIndex by remember(existingTest?.id) { mutableStateOf<Int?>(null) }
    var questionText by remember { mutableStateOf("") }
    var optionA by remember { mutableStateOf("") }
    var optionB by remember { mutableStateOf("") }
    var optionC by remember { mutableStateOf("") }
    var optionD by remember { mutableStateOf("") }
    var correctAnswerIndex by remember { mutableIntStateOf(0) }
    var difficulty by remember { mutableStateOf("Medio") }
    var isFinalTest by remember { mutableStateOf(true) }
    var questionError by remember { mutableStateOf<String?>(null) }

    fun clearQuestionFields() {
        editingDraftIndex = null
        questionText = ""
        optionA = ""
        optionB = ""
        optionC = ""
        optionD = ""
        correctAnswerIndex = 0
        difficulty = "Medio"
        isFinalTest = true
        questionError = null
    }

    fun loadQuestionIntoBuilder(index: Int, draft: DraftQuestion) {
        editingDraftIndex = index
        questionText = draft.questionText
        optionA = draft.optionA
        optionB = draft.optionB
        optionC = draft.optionC
        optionD = draft.optionD
        correctAnswerIndex = draft.correctAnswerIndex
        difficulty = draft.difficulty
        isFinalTest = draft.isFinalTest
        questionError = null
    }

    fun trySaveDraftQuestion(): Boolean {
        if (questionText.isBlank() || optionA.isBlank() || optionB.isBlank() || optionC.isBlank() || optionD.isBlank()) {
            questionError = "Completa el enunciado y las 4 alternativas (A, B, C y D)."
            return false
        }
        val editIndex = editingDraftIndex
        if (editIndex != null && editIndex in draftQuestions.indices) {
            val previous = draftQuestions[editIndex]
            draftQuestions[editIndex] = previous.copy(
                questionText = questionText.trim(),
                optionA = optionA.trim(),
                optionB = optionB.trim(),
                optionC = optionC.trim(),
                optionD = optionD.trim(),
                correctAnswerIndex = correctAnswerIndex,
                difficulty = difficulty,
                isFinalTest = isFinalTest
            )
        } else {
            draftQuestions.add(
                DraftQuestion(
                    questionText = questionText.trim(),
                    optionA = optionA.trim(),
                    optionB = optionB.trim(),
                    optionC = optionC.trim(),
                    optionD = optionD.trim(),
                    correctAnswerIndex = correctAnswerIndex,
                    difficulty = difficulty,
                    isFinalTest = isFinalTest,
                    isExisting = false
                )
            )
        }
        clearQuestionFields()
        return true
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = if (isEditing) "Editar Evaluación" else "Crear Nueva Evaluación",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isEditing && isPublished) {
                        "$subjectTitle • Evaluación publicada (editable)"
                    } else {
                        subjectTitle
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Título de la evaluación *") },
                        placeholder = { Text("Ej: Evaluación Unidad 1 • Fracciones") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Descripción / Instrucciones") },
                        placeholder = { Text("Describe los objetivos o indicaciones...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 3
                    )

                    if (oas.isNotEmpty()) {
                        Text(
                            text = "Objetivo de Aprendizaje (OA) asociado:",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            oas.forEach { oa ->
                                FilterChip(
                                    selected = selectedOaId == oa.id,
                                    onClick = { selectedOaId = oa.id },
                                    label = {
                                        Text(
                                            if (oa.isEnabled) oa.code else "${oa.code} (Deshabilitado)"
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEditing) "Publicada para estudiantes" else "Publicar inmediatamente",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Switch(
                            checked = isPublished,
                            onCheckedChange = { isPublished = it }
                        )
                    }

                    HorizontalDivider()

                    Text(
                        text = "Preguntas de la evaluación (${draftQuestions.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    draftQuestions.forEachIndexed { idx, draft ->
                        val isCurrentlyEditingThis = editingDraftIndex == idx
                        Surface(
                            color = if (isCurrentlyEditingThis) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${idx + 1}. ${draft.questionText}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val letter = listOf("A", "B", "C", "D")
                                        .getOrElse(draft.correctAnswerIndex) { "A" }
                                    Text(
                                        text = "${if (draft.isFinalTest) "Prueba Final" else "Práctica"} • ${draft.difficulty} • Correcta: $letter",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { loadQuestionIntoBuilder(idx, draft) }) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Editar pregunta",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (editingDraftIndex == idx) {
                                                clearQuestionFields()
                                            } else if (editingDraftIndex != null && editingDraftIndex!! > idx) {
                                                editingDraftIndex = editingDraftIndex!! - 1
                                            }
                                            draftQuestions.removeAt(idx)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Quitar pregunta",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (editingDraftIndex != null) {
                                        "Editando pregunta #${editingDraftIndex!! + 1}"
                                    } else {
                                        "Agregar pregunta (opcional)"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (editingDraftIndex != null) {
                                    TextButton(onClick = { clearQuestionFields() }) {
                                        Text("Cancelar")
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = questionText,
                                onValueChange = {
                                    questionText = it
                                    questionError = null
                                },
                                label = { Text("Enunciado de la pregunta") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                maxLines = 3
                            )

                            OutlinedTextField(
                                value = optionA,
                                onValueChange = {
                                    optionA = it
                                    questionError = null
                                },
                                label = { Text("Alternativa A") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = optionB,
                                onValueChange = {
                                    optionB = it
                                    questionError = null
                                },
                                label = { Text("Alternativa B") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = optionC,
                                onValueChange = {
                                    optionC = it
                                    questionError = null
                                },
                                label = { Text("Alternativa C") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = optionD,
                                onValueChange = {
                                    optionD = it
                                    questionError = null
                                },
                                label = { Text("Alternativa D") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Text(
                                text = "Respuesta correcta:",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("A", "B", "C", "D").forEachIndexed { idx, label ->
                                    FilterChip(
                                        selected = correctAnswerIndex == idx,
                                        onClick = { correctAnswerIndex = idx },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            Text(
                                text = "Dificultad y tipo:",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Fácil", "Medio", "Desafío").forEach { level ->
                                    FilterChip(
                                        selected = difficulty == level,
                                        onClick = { difficulty = level },
                                        label = { Text(level) }
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = isFinalTest,
                                    onClick = { isFinalTest = true },
                                    label = { Text("Prueba Final") }
                                )
                                FilterChip(
                                    selected = !isFinalTest,
                                    onClick = { isFinalTest = false },
                                    label = { Text("Práctica") }
                                )
                            }

                            if (questionError != null) {
                                Text(
                                    text = questionError!!,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = { trySaveDraftQuestion() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = if (editingDraftIndex != null) Icons.Default.CheckCircle else Icons.Default.Add,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (editingDraftIndex != null) {
                                        "Actualizar pregunta en la lista"
                                    } else {
                                        "Agregar pregunta a la evaluación"
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val hasPendingInput = questionText.isNotBlank() ||
                                optionA.isNotBlank() ||
                                optionB.isNotBlank() ||
                                optionC.isNotBlank() ||
                                optionD.isNotBlank()
                            if (hasPendingInput && !trySaveDraftQuestion()) {
                                return@Button
                            }
                            onSaveEvaluation(
                                title.trim(),
                                description.trim(),
                                selectedOaId,
                                isPublished,
                                draftQuestions.toList()
                            )
                        },
                        enabled = title.isNotBlank()
                    ) {
                        Text(if (isEditing) "Guardar Cambios" else "Guardar Evaluación")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionEditorDialog(
    oa: OaEntity,
    existingQuestion: ActivityQuestionEntity?,
    onDismiss: () -> Unit,
    onSaveQuestion: (
        title: String,
        questionText: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        correctAnswerIndex: Int,
        difficulty: String,
        isFinalTest: Boolean
    ) -> Unit
) {
    val isEditing = existingQuestion != null
    var title by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.title ?: "") }
    var questionText by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.questionText ?: "") }
    var optionA by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.optionA ?: "") }
    var optionB by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.optionB ?: "") }
    var optionC by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.optionC ?: "") }
    var optionD by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.optionD ?: "") }
    var correctAnswerIndex by remember(existingQuestion?.id) { mutableIntStateOf(existingQuestion?.correctAnswerIndex ?: 0) }
    var difficulty by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.difficulty ?: "Medio") }
    var isFinalTest by remember(existingQuestion?.id) { mutableStateOf(existingQuestion?.isFinalTest ?: true) }

    val canSave = questionText.isNotBlank() &&
        optionA.isNotBlank() &&
        optionB.isNotBlank() &&
        optionC.isNotBlank() &&
        optionD.isNotBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = if (isEditing) "Editar Pregunta • ${oa.code}" else "Nueva Pregunta • ${oa.code}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Título corto (opcional)") },
                        placeholder = { Text("Ej: Evaluación OA - Pregunta 3") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = questionText,
                        onValueChange = { questionText = it },
                        label = { Text("Enunciado de la pregunta *") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4
                    )
                    OutlinedTextField(
                        value = optionA,
                        onValueChange = { optionA = it },
                        label = { Text("Alternativa A *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = optionB,
                        onValueChange = { optionB = it },
                        label = { Text("Alternativa B *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = optionC,
                        onValueChange = { optionC = it },
                        label = { Text("Alternativa C *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = optionD,
                        onValueChange = { optionD = it },
                        label = { Text("Alternativa D *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Text(
                        text = "Respuesta correcta:",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("A", "B", "C", "D").forEachIndexed { idx, label ->
                            FilterChip(
                                selected = correctAnswerIndex == idx,
                                onClick = { correctAnswerIndex = idx },
                                label = { Text(label) }
                            )
                        }
                    }

                    Text(
                        text = "Dificultad:",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Fácil", "Medio", "Desafío").forEach { level ->
                            FilterChip(
                                selected = difficulty == level,
                                onClick = { difficulty = level },
                                label = { Text(level) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isFinalTest,
                            onClick = { isFinalTest = true },
                            label = { Text("Prueba Final") }
                        )
                        FilterChip(
                            selected = !isFinalTest,
                            onClick = { isFinalTest = false },
                            label = { Text("Práctica") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSaveQuestion(
                                title,
                                questionText,
                                optionA,
                                optionB,
                                optionC,
                                optionD,
                                correctAnswerIndex,
                                difficulty,
                                isFinalTest
                            )
                        },
                        enabled = canSave
                    ) {
                        Text(if (isEditing) "Guardar Cambios" else "Guardar Pregunta")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportsTab(
    reports: List<PedagogicalReportEntity>,
    onValidateReport: (String) -> Unit,
    onEditReport: (PedagogicalReportEntity) -> Unit,
    onDeleteReport: (PedagogicalReportEntity) -> Unit,
    onDownloadReport: (PedagogicalReportEntity) -> Unit
) {
    if (reports.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Aún no se han generado informes pedagógicos para esta asignatura. Aparecerán aquí cuando un estudiante complete una prueba o actividad de OA.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(reports, key = { it.id }) { report ->
                ReportCard(
                    report = report,
                    onValidate = { onValidateReport(report.id) },
                    onEdit = { onEditReport(report) },
                    onDelete = { onDeleteReport(report) },
                    onDownload = { onDownloadReport(report) }
                )
            }
        }
    }
}

@Composable
private fun ReportCard(
    report: PedagogicalReportEntity,
    onValidate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDownload: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Estudiante: ${report.studentFictionalName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${report.subjectTitle} • ${report.oaCode} • ${report.courseName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (report.unitTitle.isNotBlank()) {
                        Text(
                            text = report.unitTitle,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Surface(
                    color = if (report.status == ReportStatus.VALIDADO) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = report.status.displayName,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (report.status == ReportStatus.VALIDADO) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Rendimiento: ${report.scorePercentage}%",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Correctas: ${report.correctCount} / ${report.totalCount}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Fortalezas:",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = report.strengthsSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Contenidos a Reforzar:",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = report.reinforcementSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Fecha: ${report.dateFormatted} • Docente: ${report.teacherResponsible}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Editar", color = MaterialTheme.colorScheme.primary)
                }

                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDownload,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Descargar", color = MaterialTheme.colorScheme.primary)
                }

                if (report.status != ReportStatus.VALIDADO) {
                    Button(
                        onClick = onValidate,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Validar", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportEditorDialog(
    report: PedagogicalReportEntity,
    onDismiss: () -> Unit,
    onSaveReport: (PedagogicalReportEntity) -> Unit
) {
    var studentName by remember(report.id) { mutableStateOf(report.studentFictionalName) }
    var courseName by remember(report.id) { mutableStateOf(report.courseName) }
    var unitTitle by remember(report.id) { mutableStateOf(report.unitTitle) }
    var correctText by remember(report.id) { mutableStateOf(report.correctCount.toString()) }
    var totalText by remember(report.id) { mutableStateOf(report.totalCount.toString()) }
    var scoreText by remember(report.id) { mutableStateOf(report.scorePercentage.toString()) }
    var strengthsSummary by remember(report.id) { mutableStateOf(report.strengthsSummary) }
    var reinforcementSummary by remember(report.id) { mutableStateOf(report.reinforcementSummary) }
    var teacherResponsible by remember(report.id) { mutableStateOf(report.teacherResponsible) }
    var status by remember(report.id) { mutableStateOf(report.status) }

    val canSave = studentName.isNotBlank() && courseName.isNotBlank() && unitTitle.isNotBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Modificar Informe Pedagógico",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${report.subjectTitle} • ${report.oaCode}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = studentName,
                        onValueChange = { studentName = it },
                        label = { Text("Estudiante *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = courseName,
                        onValueChange = { courseName = it },
                        label = { Text("Curso *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = unitTitle,
                        onValueChange = { unitTitle = it },
                        label = { Text("Evaluación / Unidad *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = correctText,
                            onValueChange = { input ->
                                val digits = input.filter { it.isDigit() }
                                correctText = digits
                                val c = digits.toIntOrNull()
                                val t = totalText.toIntOrNull()
                                if (c != null && t != null && t > 0) {
                                    scoreText = ((c.coerceIn(0, t) * 100) / t).toString()
                                }
                            },
                            label = { Text("Correctas") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = totalText,
                            onValueChange = { input ->
                                val digits = input.filter { it.isDigit() }
                                totalText = digits
                                val c = correctText.toIntOrNull()
                                val t = digits.toIntOrNull()
                                if (c != null && t != null && t > 0) {
                                    scoreText = ((c.coerceIn(0, t) * 100) / t).toString()
                                }
                            },
                            label = { Text("Total") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = scoreText,
                            onValueChange = { input ->
                                scoreText = input.filter { it.isDigit() }
                            },
                            label = { Text("Logro %") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    OutlinedTextField(
                        value = strengthsSummary,
                        onValueChange = { strengthsSummary = it },
                        label = { Text("Fortalezas") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4
                    )

                    OutlinedTextField(
                        value = reinforcementSummary,
                        onValueChange = { reinforcementSummary = it },
                        label = { Text("Contenidos a Reforzar") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4
                    )

                    OutlinedTextField(
                        value = teacherResponsible,
                        onValueChange = { teacherResponsible = it },
                        label = { Text("Docente Responsable") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Text(
                        text = "Estado del informe:",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = status == ReportStatus.PENDIENTE_VALIDACION,
                            onClick = { status = ReportStatus.PENDIENTE_VALIDACION },
                            label = { Text("Pendiente") }
                        )
                        FilterChip(
                            selected = status == ReportStatus.VALIDADO,
                            onClick = { status = ReportStatus.VALIDADO },
                            label = { Text("Validado") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val safeTotal = (totalText.toIntOrNull() ?: report.totalCount).coerceAtLeast(0)
                            val safeCorrect = (correctText.toIntOrNull() ?: report.correctCount).coerceIn(0, safeTotal)
                            val safeScore = (scoreText.toIntOrNull() ?: report.scorePercentage).coerceIn(0, 100)
                            onSaveReport(
                                report.copy(
                                    studentFictionalName = studentName.trim().take(100),
                                    courseName = courseName.trim().take(80),
                                    unitTitle = unitTitle.trim().take(200),
                                    correctCount = safeCorrect,
                                    totalCount = safeTotal,
                                    scorePercentage = safeScore,
                                    strengthsSummary = strengthsSummary.trim().take(2000),
                                    reinforcementSummary = reinforcementSummary.trim().take(2000),
                                    teacherResponsible = teacherResponsible.trim().take(100),
                                    status = status
                                )
                            )
                        },
                        enabled = canSave
                    ) {
                        Text("Guardar Cambios")
                    }
                }
            }
        }
    }
}
