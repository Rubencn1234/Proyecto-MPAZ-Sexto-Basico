package com.example.proyectoappsmobiles.util

import com.example.proyectoappsmobiles.data.local.entity.OaEntity
import com.example.proyectoappsmobiles.data.local.entity.PedagogicalReportEntity
import com.example.proyectoappsmobiles.data.local.entity.SubjectEntity
import com.example.proyectoappsmobiles.data.local.entity.UnitEntity
import com.example.proyectoappsmobiles.data.local.entity.UserEntity
import com.example.proyectoappsmobiles.data.model.ReportStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportGenerator {

    fun generateReport(
        student: UserEntity,
        subject: SubjectEntity,
        unit: UnitEntity,
        oa: OaEntity,
        correctCount: Int,
        totalCount: Int,
        evaluationTitle: String? = null
    ): PedagogicalReportEntity {
        val safeTotal = totalCount.coerceAtLeast(0)
        val safeCorrect = correctCount.coerceIn(0, safeTotal)
        val scorePercentage = if (safeTotal > 0) (safeCorrect * 100) / safeTotal else 100
        val isMastered = scorePercentage >= 70
        val contextLabel = evaluationTitle?.trim()?.takeIf { it.isNotEmpty() } ?: unit.title

        val strengths = if (safeTotal == 0) {
            "El estudiante completó la evaluación \"$contextLabel\" asociada al ${oa.code} (${oa.axis}) en ${subject.title}."
        } else if (isMastered) {
            "El estudiante demuestra un nivel satisfactorio de logro en \"$contextLabel\" (${oa.code} • ${oa.axis}). Comprende los conceptos clave de ${subject.title} y resuelve adecuadamente los ítems de evaluación."
        } else {
            "El estudiante identifica parcialmente algunos elementos iniciales en \"$contextLabel\" (${oa.code} • ${oa.axis}), mostrando disposición durante la ejecución de las actividades."
        }

        val reinforcement = if (isMastered) {
            "Se sugiere continuar con desafíos de mayor complejidad y apoyar a pares en actividades colaborativas."
        } else {
            "Se recomienda reexaminar la explicación conceptual, realizar actividades guiadas adicionales y solicitar mediación pedagógica docente en ${subject.title}."
        }

        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val formattedDate = dateFormat.format(Date())
        val timestampSuffix = System.currentTimeMillis()

        return PedagogicalReportEntity(
            id = "RPT_${student.id}_${oa.id}_$timestampSuffix",
            studentFictionalName = student.name.trim().ifEmpty { "Estudiante" }.take(100),
            courseName = student.courseName.trim().ifEmpty { "6.º Básico A" }.take(80),
            subjectTitle = subject.title.trim().ifEmpty { "Asignatura" }.take(120),
            unitTitle = contextLabel.trim().ifEmpty { "Unidad de Estudio" }.take(200),
            oaCode = oa.code.trim().ifEmpty { "OA" }.take(40),
            scorePercentage = scorePercentage.coerceIn(0, 100),
            correctCount = safeCorrect,
            totalCount = safeTotal,
            strengthsSummary = strengths.take(2000),
            reinforcementSummary = reinforcement.take(2000),
            dateFormatted = formattedDate,
            teacherResponsible = "Pendiente de Asignación",
            status = ReportStatus.PENDIENTE_VALIDACION
        )
    }
}
