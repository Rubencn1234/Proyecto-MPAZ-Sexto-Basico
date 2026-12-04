package com.example.proyectoappsmobiles.data.remote

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings

object FirebaseModule {

    object Collections {
        const val USERS = "users"
        const val SUBJECTS = "subjects"
        const val UNITS = "units"
        const val OAS = "oas"
        const val CONTENTS = "contents"
        const val ACTIVITY_QUESTIONS = "activity_questions"
        const val TEACHER_CONFIGS = "teacher_configs"
        const val STUDENT_PROGRESS = "student_progress"
        const val PEDAGOGICAL_REPORTS = "pedagogical_reports"
        const val SUBJECT_TESTS = "subject_tests"
    }

    val auth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance()
    }

    val firestore: FirebaseFirestore by lazy {
        Firebase.firestore.apply {
            firestoreSettings = firestoreSettings {
                setLocalCacheSettings(persistentCacheSettings {})
            }
        }
    }
}
