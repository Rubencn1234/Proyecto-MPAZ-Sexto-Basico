package com.example.proyectoappsmobiles.ui.estudiante

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.proyectoappsmobiles.data.local.entity.ActivityQuestionEntity
import com.example.proyectoappsmobiles.data.local.entity.PedagogicalReportEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EstudianteActivityScreen(
    viewModel: EstudianteViewModel,
    onBack: () -> Unit
) {
    val selectedSubject by viewModel.selectedSubject.collectAsState()
    val selectedOa by viewModel.selectedOa.collectAsState()
    val teacherConfig by viewModel.teacherConfig.collectAsState()
    val practiceQuestions by viewModel.practiceQuestions.collectAsState()
    val userAnswers = remember { mutableStateMapOf<String, Int>() }
    val isSubmittedMap = remember { mutableStateMapOf<String, Boolean>() }
    var generatedReport by remember { mutableStateOf<PedagogicalReportEntity?>(null) }
    val context = LocalContext.current
    val isOaBlocked = selectedOa?.isEnabled == false || teacherConfig?.isAssignedToStudents == false

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Actividades y Desafíos",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = selectedOa?.let { "${selectedSubject?.title ?: ""} • ${it.code}" } ?: (selectedSubject?.title ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Ejercicios Prácticos",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Responde todas las alternativas para completar el OA. Al terminar, se generará un informe pedagógico para tu docente.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (isOaBlocked) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Objetivo de Aprendizaje Deshabilitado",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Este OA no se encuentra habilitado en este momento.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            } else if (practiceQuestions.isEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "No hay actividades formativas asignadas en este momento.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        if (selectedOa != null && generatedReport == null) {
                            Button(
                                onClick = {
                                    viewModel.submitPracticeOa(
                                        oaId = selectedOa?.id ?: "",
                                        selectedAnswers = emptyMap(),
                                        questions = emptyList(),
                                        onComplete = { report ->
                                            generatedReport = report
                                            Toast.makeText(
                                                context,
                                                "Informe pedagógico generado y enviado al docente",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("COMPLETAR OA Y GENERAR INFORME")
                            }
                        }
                    }
                }
            } else {
                items(practiceQuestions) { q ->
                    PracticeQuestionCard(
                        question = q,
                        selectedOption = userAnswers[q.id],
                        isSubmitted = isSubmittedMap[q.id] ?: false,
                        onOptionSelect = { optionIndex ->
                            userAnswers[q.id] = optionIndex
                        },
                        onSubmitAnswer = {
                            isSubmittedMap[q.id] = true
                            val isCorrect = userAnswers[q.id] == q.correctAnswerIndex
                            val msg = if (isCorrect) "¡Excelente! Respuesta Correcta." else "Respuesta incorrecta."
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

                            val allSubmitted = practiceQuestions.all { isSubmittedMap[it.id] == true }
                            if (allSubmitted && generatedReport == null) {
                                viewModel.submitPracticeOa(
                                    oaId = selectedOa?.id ?: q.oaId,
                                    selectedAnswers = userAnswers.toMap(),
                                    questions = practiceQuestions,
                                    onComplete = { report ->
                                        generatedReport = report
                                        if (report != null) {
                                            Toast.makeText(
                                                context,
                                                "OA completado (${report.scorePercentage}%). Informe enviado al docente.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                )
                            }
                        }
                    )
                }
            }

            generatedReport?.let { report ->
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "¡Actividad del OA Completada!",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Se generó el informe pedagógico para ${report.studentFictionalName} (${report.oaCode} • ${report.scorePercentage}%) y fue enviado a tu docente.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = onBack,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("VOLVER AL CONTENIDO")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PracticeQuestionCard(
    question: ActivityQuestionEntity,
    selectedOption: Int?,
    isSubmitted: Boolean,
    onOptionSelect: (Int) -> Unit,
    onSubmitAnswer: () -> Unit
) {
    val options = listOf(question.optionA, question.optionB, question.optionC, question.optionD)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top // Alineación superior en caso de títulos largos
            ) {
                Text(
                    text = question.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f).padding(end = 8.dp) // Fuerza al título a respetar el espacio
                )

                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Dificultad: ${question.difficulty}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = question.questionText,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            options.forEachIndexed { index, optionText ->
                val isSelected = selectedOption == index
                val isCorrectOption = index == question.correctAnswerIndex

                val cardBg = if (isSubmitted) {
                    when {
                        isCorrectOption -> MaterialTheme.colorScheme.secondaryContainer
                        isSelected -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                } else if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable(enabled = !isSubmitted) { onOptionSelect(index) },
                    shape = RoundedCornerShape(12.dp),
                    color = cardBg
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { if (!isSubmitted) onOptionSelect(index) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = optionText,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                            color = if (isSelected || (isSubmitted && isCorrectOption)) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (isSubmitted && isCorrectOption) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        } else if (isSubmitted && isSelected && !isCorrectOption) {
                            Icon(
                                imageVector = Icons.Default.Error,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (!isSubmitted) {
                Button(
                    onClick = onSubmitAnswer,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = selectedOption != null,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Confirmar Respuesta")
                }
            } else {
                val isCorrect = selectedOption == question.correctAnswerIndex
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isCorrect) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                            RoundedCornerShape(10.dp)
                        )
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (isCorrect) "¡Muy bien! Respuesta correcta confirmada y guardada." else "Respuesta incorrecta. Revisa la explicación del contenido.",
                        fontWeight = FontWeight.Bold,
                        color = if (isCorrect) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}