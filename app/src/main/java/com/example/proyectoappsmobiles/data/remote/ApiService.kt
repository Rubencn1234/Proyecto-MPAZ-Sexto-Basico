package com.example.proyectoappsmobiles.data.remote

import com.example.proyectoappsmobiles.data.local.entity.OaEntity
import com.example.proyectoappsmobiles.data.local.entity.PedagogicalReportEntity
import com.example.proyectoappsmobiles.data.local.entity.SubjectEntity
import com.example.proyectoappsmobiles.data.local.entity.TeacherConfigEntity
import com.example.proyectoappsmobiles.ui.docente.SubjectTestItem
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @GET("api/docente/subjects")
    suspend fun getSubjects(): List<SubjectEntity>

    @GET("api/docente/subjects/{subjectId}/tests")
    suspend fun getTestsBySubject(@Path("subjectId") subjectId: String): List<SubjectTestItem>

    @PATCH("api/docente/tests/{testId}/publish")
    suspend fun toggleTestPublish(
        @Path("testId") testId: String,
        @Body body: Map<String, Boolean>
    ): SubjectTestItem

    @GET("api/docente/subjects/{subjectId}/oas")
    suspend fun getOasBySubject(@Path("subjectId") subjectId: String): List<OaEntity>

    @GET("api/docente/configs")
    suspend fun getTeacherConfigs(): List<TeacherConfigEntity>

    @PUT("api/docente/configs/{oaId}")
    suspend fun updateTeacherConfig(
        @Path("oaId") oaId: String,
        @Body config: TeacherConfigEntity
    ): TeacherConfigEntity

    @GET("api/docente/reports")
    suspend fun getReports(@Query("subjectTitle") subjectTitle: String? = null): List<PedagogicalReportEntity>

    @PATCH("api/docente/reports/{reportId}/validate")
    suspend fun validateReport(
        @Path("reportId") reportId: String,
        @Body body: Map<String, String>
    ): PedagogicalReportEntity
}