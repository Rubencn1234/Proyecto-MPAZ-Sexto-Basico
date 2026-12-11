package com.example.proyectoappsmobiles.data.repository

import com.example.proyectoappsmobiles.data.local.AppDatabase
import com.example.proyectoappsmobiles.data.local.entity.ActivityQuestionEntity
import com.example.proyectoappsmobiles.data.local.entity.ContentEntity
import com.example.proyectoappsmobiles.data.local.entity.OaEntity
import com.example.proyectoappsmobiles.data.local.entity.PedagogicalReportEntity
import com.example.proyectoappsmobiles.data.local.entity.QuestionAttemptEntity
import com.example.proyectoappsmobiles.data.local.entity.StudentProgressEntity
import com.example.proyectoappsmobiles.data.local.entity.SubjectEntity
import com.example.proyectoappsmobiles.data.local.entity.SubjectTestEntity
import com.example.proyectoappsmobiles.data.local.entity.TeacherConfigEntity
import com.example.proyectoappsmobiles.data.local.entity.UnitEntity
import com.example.proyectoappsmobiles.data.local.entity.UserEntity
import com.example.proyectoappsmobiles.data.model.ContentStatus
import com.example.proyectoappsmobiles.data.model.ReportStatus
import com.example.proyectoappsmobiles.data.model.TestApprovalStatus
import com.example.proyectoappsmobiles.data.model.UserRole
import com.example.proyectoappsmobiles.data.remote.FirebaseModule
import com.example.proyectoappsmobiles.data.remote.FirestoreDataSource
import com.example.proyectoappsmobiles.util.ReportGenerator
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.tasks.await

class AppRepository(
    private val db: AppDatabase,
    private val remoteDataSource: FirestoreDataSource = FirestoreDataSource(),
    private val authProvider: () -> FirebaseAuth = { FirebaseModule.auth }
) {

    private inline fun safeRemote(block: () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Si no hay conexión o Firestore aún no está habilitado, se mantiene la persistencia local
        }
    }

    // Firebase Authentication + User Profile
    fun getCurrentFirebaseUserId(): String? = authProvider().currentUser?.uid

    suspend fun signInWithEmail(email: String, password: String): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase()
        val isAdminCredentials = cleanEmail == "admin@admin.cl" && password == "123456"

        return try {
            val authResult = try {
                authProvider()
                    .signInWithEmailAndPassword(cleanEmail, password)
                    .await()
            } catch (signInError: Exception) {
                if (signInError is CancellationException) throw signInError
                if (isAdminCredentials) {
                    try {
                        authProvider()
                            .createUserWithEmailAndPassword(cleanEmail, password)
                            .await()
                    } catch (createError: Exception) {
                        if (createError is CancellationException) throw createError
                        if (createError is FirebaseNetworkException) {
                            val offlineAdmin = UserEntity(
                                id = "admin_01",
                                email = "admin@admin.cl",
                                name = "Administrador del Sistema",
                                role = UserRole.ADMIN,
                                courseName = "Administración"
                            )
                            db.userDao().insertUsers(listOf(offlineAdmin))
                            return Result.success(offlineAdmin)
                        }
                        if (createError is FirebaseAuthUserCollisionException) {
                            throw signInError
                        }
                        throw createError
                    }
                } else {
                    throw signInError
                }
            }

            val firebaseUser = authResult.user
                ?: return Result.failure(IllegalStateException("No se pudo obtener el usuario autenticado."))

            val remoteProfile = try {
                remoteDataSource.getUserById(firebaseUser.uid)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }

            val localUsers = db.userDao().getAllUsers().firstOrNull().orEmpty()
            val matchingLocal = localUsers.find {
                it.email.equals(cleanEmail, ignoreCase = true)
            }

            val resolvedUser = if (cleanEmail == "admin@admin.cl") {
                val adminProfile = UserEntity(
                    id = firebaseUser.uid,
                    email = firebaseUser.email ?: "admin@admin.cl",
                    name = remoteProfile?.name
                        ?: matchingLocal?.name
                        ?: "Administrador del Sistema",
                    role = UserRole.ADMIN,
                    courseName = remoteProfile?.courseName
                        ?: matchingLocal?.courseName
                        ?: "Administración"
                )
                if (remoteProfile?.role != UserRole.ADMIN) {
                    safeRemote { remoteDataSource.saveUser(adminProfile) }
                }
                adminProfile
            } else {
                remoteProfile ?: run {
                    val newProfile = UserEntity(
                        id = firebaseUser.uid,
                        email = firebaseUser.email ?: cleanEmail,
                        name = matchingLocal?.name
                            ?: firebaseUser.displayName?.takeIf { it.isNotBlank() }
                            ?: cleanEmail.substringBefore("@"),
                        role = matchingLocal?.role ?: UserRole.ESTUDIANTE,
                        courseName = matchingLocal?.courseName ?: "6.º Básico A"
                    )
                    safeRemote { remoteDataSource.saveUser(newProfile) }
                    newProfile
                }
            }

            if (matchingLocal != null && matchingLocal.id != resolvedUser.id) {
                db.userDao().deleteUserById(matchingLocal.id)
            }

            db.userDao().insertUsers(listOf(resolvedUser))
            syncFromFirebase()
            Result.success(resolvedUser)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun registerWithEmail(
        name: String,
        email: String,
        password: String,
        courseName: String = "6.º Básico A"
    ): Result<UserEntity> {
        return try {
            val authResult = authProvider()
                .createUserWithEmailAndPassword(email.trim(), password)
                .await()
            val firebaseUser = authResult.user
                ?: return Result.failure(IllegalStateException("No se pudo crear el usuario."))

            val cleanName = name.trim().ifBlank { email.substringBefore("@") }
            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(cleanName)
                .build()
            safeRemote { firebaseUser.updateProfile(profileUpdates).await() }

            val newUser = UserEntity(
                id = firebaseUser.uid,
                email = firebaseUser.email ?: email.trim(),
                name = cleanName,
                role = UserRole.ESTUDIANTE,
                courseName = courseName
            )

            db.userDao().insertUsers(listOf(newUser))
            safeRemote { remoteDataSource.saveUser(newUser) }
            syncFromFirebase()
            Result.success(newUser)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun signOut() {
        authProvider().signOut()
    }

    // Users
    fun getAllUsers(): Flow<List<UserEntity>> = db.userDao().getAllUsers()
    suspend fun getUserById(userId: String): UserEntity? = db.userDao().getUserById(userId)

    suspend fun updateUserAccount(user: UserEntity) {
        val localUsers = db.userDao().getAllUsers().firstOrNull().orEmpty()
        val duplicates = localUsers.filter {
            it.email.equals(user.email, ignoreCase = true) && it.id != user.id
        }
        duplicates.forEach { dup ->
            val updatedDup = dup.copy(
                name = user.name,
                role = user.role,
                courseName = user.courseName
            )
            db.userDao().insertUsers(listOf(updatedDup))
            safeRemote { remoteDataSource.saveUser(updatedDup) }
        }

        db.userDao().insertUsers(listOf(user))
        safeRemote { remoteDataSource.saveUser(user) }
    }

    suspend fun syncUsersFromFirebase() {
        getCurrentFirebaseUserId() ?: return
        safeRemote {
            val remoteUsers = remoteDataSource.getAllUsers()
            if (remoteUsers.isNotEmpty()) {
                val remoteEmails = remoteUsers.map { it.email.lowercase() }.toSet()
                val remoteIds = remoteUsers.map { it.id }.toSet()
                val localUsers = db.userDao().getAllUsers().firstOrNull().orEmpty()
                localUsers
                    .filter { it.id !in remoteIds && it.email.lowercase() in remoteEmails }
                    .forEach { db.userDao().deleteUserById(it.id) }
                db.userDao().insertUsers(remoteUsers)
            }
        }
    }

    // Curriculum
    fun getAllSubjects(): Flow<List<SubjectEntity>> = db.curriculumDao().getAllSubjects()
    fun getUnitsForSubject(subjectId: String): Flow<List<UnitEntity>> = db.curriculumDao().getUnitsForSubject(subjectId)
    fun getAllUnits(): Flow<List<UnitEntity>> = db.curriculumDao().getAllUnits()
    fun getOasForUnit(unitId: String): Flow<List<OaEntity>> = db.curriculumDao().getOasForUnit(unitId)
    fun getAllOas(): Flow<List<OaEntity>> = db.curriculumDao().getAllOas()
    suspend fun getOaById(oaId: String): OaEntity? = db.curriculumDao().getOaById(oaId)
    suspend fun setOaEnabled(oa: OaEntity, isEnabled: Boolean) {
        val updated = oa.copy(isEnabled = isEnabled)
        db.curriculumDao().updateOaEnabled(oa.id, isEnabled)
        safeRemote { remoteDataSource.saveOa(updated) }
    }

    // Content (UTP & General)
    fun getAllContents(): Flow<List<ContentEntity>> = db.contentDao().getAllContents()
    fun getContentsForOa(oaId: String): Flow<List<ContentEntity>> = db.contentDao().getContentsForOa(oaId)
    suspend fun updateContentStatus(contentId: String, newStatus: ContentStatus) {
        db.contentDao().updateContentStatus(contentId, newStatus)
        safeRemote { remoteDataSource.updateContentStatus(contentId, newStatus) }
    }

    // Teacher Config, Tests & Questions
    fun getPracticeQuestionsForOa(oaId: String): Flow<List<ActivityQuestionEntity>> = db.activityDao().getPracticeQuestionsForOa(oaId)
    fun getFinalTestQuestionsForOa(oaId: String): Flow<List<ActivityQuestionEntity>> = db.activityDao().getFinalTestQuestionsForOa(oaId)
    fun getAllQuestionsForOa(oaId: String): Flow<List<ActivityQuestionEntity>> = db.activityDao().getAllQuestionsForOa(oaId)
    fun getAllQuestions(): Flow<List<ActivityQuestionEntity>> = db.activityDao().getAllQuestions()
    fun getTeacherConfigForOa(oaId: String): Flow<TeacherConfigEntity?> = db.activityDao().getTeacherConfigForOa(oaId)
    fun getAllTeacherConfigs(): Flow<List<TeacherConfigEntity>> = db.activityDao().getAllTeacherConfigs()

    fun getTestsForSubject(subjectId: String): Flow<List<SubjectTestEntity>> = db.activityDao().getTestsForSubject(subjectId)
    fun getAllTests(): Flow<List<SubjectTestEntity>> = db.activityDao().getAllTests()

    suspend fun saveSubjectTest(test: SubjectTestEntity) {
        db.activityDao().insertTest(test)
        safeRemote { remoteDataSource.saveSubjectTest(test) }
    }

    suspend fun updateTestApprovalStatus(test: SubjectTestEntity, approvalStatus: TestApprovalStatus) {
        val updated = test.copy(approvalStatus = approvalStatus)
        db.activityDao().insertTest(updated)
        safeRemote { remoteDataSource.saveSubjectTest(updated) }
    }

    suspend fun saveSubjectTests(tests: List<SubjectTestEntity>) {
        db.activityDao().insertTests(tests)
    }

    suspend fun syncTestsFromFirebase() {
        val currentUid = getCurrentFirebaseUserId() ?: return
        safeRemote {
            val effectiveUser = remoteDataSource.getUserById(currentUid) ?: db.userDao().getUserById(currentUid)
            val tests = if (effectiveUser?.role == UserRole.ESTUDIANTE || effectiveUser == null) {
                remoteDataSource.getApprovedPublishedSubjectTests()
            } else {
                remoteDataSource.getSubjectTests()
            }
            if (tests.isNotEmpty()) db.activityDao().insertTests(tests)
            val questions = remoteDataSource.getActivityQuestions()
            if (questions.isNotEmpty()) db.activityDao().insertQuestions(questions)
        }
    }

    suspend fun deleteSubjectTest(testId: String) {
        db.activityDao().deleteTestById(testId)
        safeRemote { remoteDataSource.deleteSubjectTest(testId) }
    }

    suspend fun saveActivityQuestion(question: ActivityQuestionEntity) {
        db.activityDao().insertQuestion(question)
        safeRemote { remoteDataSource.saveActivityQuestion(question) }
    }

    suspend fun deleteActivityQuestion(questionId: String) {
        db.activityDao().deleteQuestionById(questionId)
        safeRemote { remoteDataSource.deleteActivityQuestion(questionId) }
    }

    suspend fun updateTeacherConfig(config: TeacherConfigEntity) {
        db.activityDao().insertOrUpdateTeacherConfig(config)
        safeRemote { remoteDataSource.saveTeacherConfig(config) }
    }

    // Student Progress & Attempt Handling
    fun getStudentProgress(studentId: String, oaId: String): Flow<StudentProgressEntity?> = db.progressDao().getProgress(studentId, oaId)

    suspend fun recordFinalTestRun(
        student: UserEntity,
        oaId: String,
        answers: Map<String, Int>, // questionId -> selectedOptionIndex
        questions: List<ActivityQuestionEntity>,
        evaluationTitle: String? = null
    ): StudentProgressEntity {
        val currentProgress = db.progressDao().getProgressDirect(student.id, oaId)
        val attemptNumber = (currentProgress?.attemptsUsed ?: 0) + 1

        var correctCount = 0
        questions.forEach { q ->
            val selected = answers[q.id] ?: -1
            val isCorrect = selected == q.correctAnswerIndex
            if (isCorrect) correctCount++

            db.progressDao().recordAttempt(
                QuestionAttemptEntity(
                    studentId = student.id,
                    oaId = oaId,
                    questionId = q.id,
                    selectedOptionIndex = selected,
                    isCorrect = isCorrect,
                    attemptNumber = attemptNumber
                )
            )
        }

        val totalCount = questions.size
        val scorePct = if (totalCount > 0) (correctCount * 100) / totalCount else 100
        val bestScore = maxOf(currentProgress?.bestScorePercentage ?: 0, scorePct)

        val updatedProgress = StudentProgressEntity(
            id = "${student.id}_$oaId",
            studentId = student.id,
            oaId = oaId,
            attemptsUsed = attemptNumber,
            bestScorePercentage = bestScore,
            isCompleted = true,
            lastUpdatedTimestamp = System.currentTimeMillis()
        )
        db.progressDao().saveProgress(updatedProgress)
        safeRemote { remoteDataSource.saveStudentProgress(updatedProgress) }

        createAndSaveReportForOa(
            student = student,
            oaId = oaId,
            correctCount = correctCount,
            totalCount = totalCount,
            evaluationTitle = evaluationTitle ?: "Prueba Final"
        )

        return updatedProgress
    }

    suspend fun recordPracticeOaRun(
        student: UserEntity,
        oaId: String,
        answers: Map<String, Int>,
        questions: List<ActivityQuestionEntity>
    ): PedagogicalReportEntity? {
        var correctCount = 0
        questions.forEach { q ->
            val selected = answers[q.id] ?: -1
            val isCorrect = selected == q.correctAnswerIndex
            if (isCorrect) correctCount++

            db.progressDao().recordAttempt(
                QuestionAttemptEntity(
                    studentId = student.id,
                    oaId = oaId,
                    questionId = q.id,
                    selectedOptionIndex = selected,
                    isCorrect = isCorrect,
                    attemptNumber = 0
                )
            )
        }

        return createAndSaveReportForOa(
            student = student,
            oaId = oaId,
            correctCount = correctCount,
            totalCount = questions.size,
            evaluationTitle = "Práctica de OA"
        )
    }

    private suspend fun createAndSaveReportForOa(
        student: UserEntity,
        oaId: String,
        correctCount: Int,
        totalCount: Int,
        evaluationTitle: String
    ): PedagogicalReportEntity? {
        val oa = db.curriculumDao().getOaById(oaId) ?: return null
        val units = db.curriculumDao().getAllUnits().firstOrNull() ?: emptyList()
        val unit = units.find { it.id == oa.unitId }
            ?: UnitEntity(oa.unitId, "", 1, "Unidad de Estudio", "")
        val subjects = db.curriculumDao().getAllSubjects().firstOrNull() ?: emptyList()
        val subject = subjects.find { it.id == unit.subjectId }
            ?: SubjectEntity(
                unit.subjectId,
                com.example.proyectoappsmobiles.data.model.SubjectType.LENGUAJE,
                "Asignatura",
                "ic_book"
            )

        val report = ReportGenerator.generateReport(
            student = student,
            subject = subject,
            unit = unit,
            oa = oa,
            correctCount = correctCount,
            totalCount = totalCount,
            evaluationTitle = "$evaluationTitle • ${oa.code}"
        )
        db.reportDao().insertReport(report)
        safeRemote { remoteDataSource.savePedagogicalReport(report) }
        return report
    }

    // Pedagogical Reports (Docente)
    fun getAllReports(): Flow<List<PedagogicalReportEntity>> = db.reportDao().getAllReports()

    suspend fun validateReport(reportId: String, teacherName: String) {
        db.reportDao().updateReportStatus(reportId, ReportStatus.VALIDADO, teacherName)
        safeRemote { remoteDataSource.validateReport(reportId, teacherName) }
    }

    suspend fun updatePedagogicalReport(report: PedagogicalReportEntity) {
        db.reportDao().insertReport(report)
        safeRemote { remoteDataSource.savePedagogicalReport(report) }
    }

    suspend fun deletePedagogicalReport(reportId: String) {
        db.reportDao().deleteReportById(reportId)
        safeRemote { remoteDataSource.deletePedagogicalReport(reportId) }
    }

    suspend fun syncReportsFromFirebase() {
        val currentUid = getCurrentFirebaseUserId() ?: return
        safeRemote {
            val effectiveUser = remoteDataSource.getUserById(currentUid) ?: db.userDao().getUserById(currentUid)
            if (effectiveUser?.role == UserRole.DOCENTE || effectiveUser?.role == UserRole.UTP) {
                val reports = remoteDataSource.getPedagogicalReports()
                if (reports.isNotEmpty()) {
                    db.reportDao().insertReports(reports)
                }
            }
        }
    }

    // Sincronización inicial desde Firebase (Cloud Firestore) hacia Room
    suspend fun syncFromFirebase() {
        val currentUid = getCurrentFirebaseUserId() ?: return
        safeRemote {
            val remoteUser = remoteDataSource.getUserById(currentUid)
            if (remoteUser != null) {
                db.userDao().insertUsers(listOf(remoteUser))
            }
            val effectiveUser = remoteUser ?: db.userDao().getUserById(currentUid)

            val subjects = remoteDataSource.getSubjects()
            if (subjects.isNotEmpty()) db.curriculumDao().insertSubjects(subjects)

            val oas = remoteDataSource.getOas()
            if (oas.isNotEmpty()) db.curriculumDao().insertOas(oas)

            val contents = if (effectiveUser?.role == UserRole.ESTUDIANTE || effectiveUser == null) {
                remoteDataSource.getPublishedContents()
            } else {
                remoteDataSource.getContents()
            }
            if (contents.isNotEmpty()) db.contentDao().insertContents(contents)

            val configs = remoteDataSource.getTeacherConfigs()
            if (configs.isNotEmpty()) db.activityDao().insertTeacherConfigs(configs)

            val tests = if (effectiveUser?.role == UserRole.ESTUDIANTE || effectiveUser == null) {
                remoteDataSource.getApprovedPublishedSubjectTests()
            } else {
                remoteDataSource.getSubjectTests()
            }
            if (tests.isNotEmpty()) db.activityDao().insertTests(tests)

            val questions = remoteDataSource.getActivityQuestions()
            if (questions.isNotEmpty()) db.activityDao().insertQuestions(questions)

            if (effectiveUser?.role == UserRole.DOCENTE || effectiveUser?.role == UserRole.UTP) {
                val reports = remoteDataSource.getPedagogicalReports()
                if (reports.isNotEmpty()) db.reportDao().insertReports(reports)
            }

            if (effectiveUser?.role == UserRole.ADMIN || effectiveUser?.role == UserRole.UTP) {
                syncUsersFromFirebase()
            }
        }
    }
}
