package com.example.proyectoappsmobiles.data.remote

import com.example.proyectoappsmobiles.data.local.entity.ContentEntity
import com.example.proyectoappsmobiles.data.local.entity.OaEntity
import com.example.proyectoappsmobiles.data.local.entity.PedagogicalReportEntity
import com.example.proyectoappsmobiles.data.local.entity.StudentProgressEntity
import com.example.proyectoappsmobiles.data.local.entity.SubjectEntity
import com.example.proyectoappsmobiles.data.local.entity.TeacherConfigEntity
import com.example.proyectoappsmobiles.data.local.entity.UserEntity
import com.example.proyectoappsmobiles.data.model.ContentOrigin
import com.example.proyectoappsmobiles.data.model.ContentStatus
import com.example.proyectoappsmobiles.data.model.ReportStatus
import com.example.proyectoappsmobiles.data.model.SubjectType
import com.example.proyectoappsmobiles.data.model.UserRole
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class FirestoreDataSource(
    private val firestoreProvider: () -> FirebaseFirestore = { FirebaseModule.firestore }
) {
    private val firestore: FirebaseFirestore
        get() = firestoreProvider()

    suspend fun getUserById(userId: String): UserEntity? {
        val doc = firestore.collection(FirebaseModule.Collections.USERS)
            .document(userId)
            .get()
            .await()
        if (!doc.exists()) return null
        val email = doc.getString("email") ?: return null
        val name = doc.getString("name") ?: return null
        val roleName = doc.getString("role") ?: UserRole.ESTUDIANTE.name
        val role = UserRole.entries.find { it.name == roleName } ?: UserRole.ESTUDIANTE
        return UserEntity(
            id = doc.id,
            email = email,
            name = name,
            role = role,
            courseName = doc.getString("courseName") ?: "6.º Básico A"
        )
    }

    suspend fun saveUser(user: UserEntity) {
        val payload = mapOf(
            "id" to user.id,
            "email" to user.email,
            "name" to user.name,
            "role" to user.role.name,
            "courseName" to user.courseName
        )
        firestore.collection(FirebaseModule.Collections.USERS)
            .document(user.id)
            .set(payload, SetOptions.merge())
            .await()
    }

    suspend fun getSubjects(): List<SubjectEntity> {
        val snapshot = firestore.collection(FirebaseModule.Collections.SUBJECTS).get().await()
        return snapshot.documents.mapNotNull { doc ->
            val title = doc.getString("title") ?: return@mapNotNull null
            val typeName = doc.getString("type") ?: SubjectType.LENGUAJE.name
            val type = SubjectType.entries.find { it.name == typeName } ?: SubjectType.LENGUAJE
            SubjectEntity(
                id = doc.id,
                type = type,
                title = title,
                iconResName = doc.getString("iconResName") ?: "ic_book"
            )
        }
    }

    suspend fun getOas(): List<OaEntity> {
        val snapshot = firestore.collection(FirebaseModule.Collections.OAS).get().await()
        return snapshot.documents.mapNotNull { doc ->
            val unitId = doc.getString("unitId") ?: return@mapNotNull null
            val code = doc.getString("code") ?: return@mapNotNull null
            OaEntity(
                id = doc.id,
                unitId = unitId,
                code = code,
                axis = doc.getString("axis") ?: "",
                description = doc.getString("description") ?: ""
            )
        }
    }

    suspend fun getContents(): List<ContentEntity> {
        val snapshot = firestore.collection(FirebaseModule.Collections.CONTENTS).get().await()
        return mapContents(snapshot.documents)
    }

    suspend fun getPublishedContents(): List<ContentEntity> {
        val snapshot = firestore.collection(FirebaseModule.Collections.CONTENTS)
            .whereEqualTo("status", ContentStatus.PUBLICADO.name)
            .get()
            .await()
        return mapContents(snapshot.documents)
    }

    private fun mapContents(documents: List<com.google.firebase.firestore.DocumentSnapshot>): List<ContentEntity> {
        return documents.mapNotNull { doc ->
            val oaId = doc.getString("oaId") ?: return@mapNotNull null
            val title = doc.getString("title") ?: return@mapNotNull null
            val originName = doc.getString("origin") ?: ContentOrigin.PROPIO.name
            val statusName = doc.getString("status") ?: ContentStatus.BORRADOR.name
            ContentEntity(
                id = doc.id,
                oaId = oaId,
                title = title,
                explanation = doc.getString("explanation") ?: "",
                exampleText = doc.getString("exampleText") ?: "",
                instructions = doc.getString("instructions") ?: "",
                visualResourceHint = doc.getString("visualResourceHint") ?: "",
                origin = ContentOrigin.entries.find { it.name == originName } ?: ContentOrigin.PROPIO,
                status = ContentStatus.entries.find { it.name == statusName } ?: ContentStatus.BORRADOR,
                referenceTextbook = doc.getString("referenceTextbook") ?: "",
                hasAudioSupport = doc.getBoolean("hasAudioSupport") ?: true
            )
        }
    }

    suspend fun updateContentStatus(contentId: String, newStatus: ContentStatus) {
        firestore.collection(FirebaseModule.Collections.CONTENTS)
            .document(contentId)
            .set(mapOf("status" to newStatus.name), SetOptions.merge())
            .await()
    }

    suspend fun getTeacherConfigs(): List<TeacherConfigEntity> {
        val snapshot = firestore.collection(FirebaseModule.Collections.TEACHER_CONFIGS).get().await()
        return snapshot.documents.map { doc ->
            TeacherConfigEntity(
                oaId = doc.id,
                maxAttemptsAllowed = (doc.getLong("maxAttemptsAllowed") ?: 3L).toInt(),
                isAssignedToStudents = doc.getBoolean("isAssignedToStudents") ?: true
            )
        }
    }

    suspend fun saveTeacherConfig(config: TeacherConfigEntity) {
        val payload = mapOf(
            "oaId" to config.oaId,
            "maxAttemptsAllowed" to config.maxAttemptsAllowed,
            "isAssignedToStudents" to config.isAssignedToStudents
        )
        firestore.collection(FirebaseModule.Collections.TEACHER_CONFIGS)
            .document(config.oaId)
            .set(payload, SetOptions.merge())
            .await()
    }

    suspend fun saveStudentProgress(progress: StudentProgressEntity) {
        val payload = mapOf(
            "id" to progress.id,
            "studentId" to progress.studentId,
            "oaId" to progress.oaId,
            "attemptsUsed" to progress.attemptsUsed,
            "bestScorePercentage" to progress.bestScorePercentage,
            "isCompleted" to progress.isCompleted,
            "lastUpdatedTimestamp" to progress.lastUpdatedTimestamp
        )
        firestore.collection(FirebaseModule.Collections.STUDENT_PROGRESS)
            .document(progress.id)
            .set(payload, SetOptions.merge())
            .await()
    }

    suspend fun savePedagogicalReport(report: PedagogicalReportEntity) {
        val payload = mapOf(
            "id" to report.id,
            "studentFictionalName" to report.studentFictionalName,
            "courseName" to report.courseName,
            "subjectTitle" to report.subjectTitle,
            "unitTitle" to report.unitTitle,
            "oaCode" to report.oaCode,
            "scorePercentage" to report.scorePercentage,
            "correctCount" to report.correctCount,
            "totalCount" to report.totalCount,
            "strengthsSummary" to report.strengthsSummary,
            "reinforcementSummary" to report.reinforcementSummary,
            "dateFormatted" to report.dateFormatted,
            "teacherResponsible" to report.teacherResponsible,
            "status" to report.status.name
        )
        firestore.collection(FirebaseModule.Collections.PEDAGOGICAL_REPORTS)
            .document(report.id)
            .set(payload, SetOptions.merge())
            .await()
    }

    suspend fun validateReport(reportId: String, teacherName: String) {
        val payload = mapOf(
            "status" to ReportStatus.VALIDADO.name,
            "teacherResponsible" to teacherName
        )
        firestore.collection(FirebaseModule.Collections.PEDAGOGICAL_REPORTS)
            .document(reportId)
            .set(payload, SetOptions.merge())
            .await()
    }
}
