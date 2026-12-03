
package com.example.finditcampus.data.repository

import com.example.finditcampus.data.model.UserProfile
import com.example.finditcampus.data.model.UserRole
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    suspend fun getCurrentUserProfile(): UserProfile? {
        val user = auth.currentUser ?: return null

        val doc = firestore.collection("users")
            .document(user.uid)
            .get()
            .await()

        if (!doc.exists()) return null

        return UserProfile(
            uid = user.uid,
            name = doc.getString("name")
                .orEmpty()
                .ifBlank {
                    user.displayName.orEmpty().ifBlank { "Campus User" }
                },
            email = doc.getString("email")
                .orEmpty()
                .ifBlank { user.email.orEmpty() },
            role = doc.getString("role") ?: "STUDENT",
            college = doc.getString("college")
                .orEmpty()
                .ifBlank { "Harvard University" },
            createdAt = doc.getLong("createdAt")
                ?: System.currentTimeMillis()
        )
    }

    suspend fun getCurrentUserRole(): UserRole? {
        val user = auth.currentUser ?: return null

        val profile = firestore.collection("users")
            .document(user.uid)
            .get()
            .await()

        if (!profile.exists()) {
            auth.signOut()
            return null
        }

        return when (profile.getString("role")) {
            "STUDENT" -> UserRole.STUDENT
            "STAFF" -> UserRole.STAFF
            else -> {
                auth.signOut()
                null
            }
        }
    }

    suspend fun sendPasswordResetEmail(email: String) {
        auth.sendPasswordResetEmail(
            email.trim().lowercase()
        ).await()
    }

    suspend fun authenticate(
        name: String,
        email: String,
        password: String,
        college: String = "Harvard University",
        isLogin: Boolean,
        requestedRole: UserRole
    ): UserRole {

        val normalizedEmail = email.trim().lowercase()

        if (normalizedEmail.isBlank()) {
            throw IllegalArgumentException("Email is required.")
        }

        if (password.isBlank()) {
            throw IllegalArgumentException("Password is required.")
        }

        val firebaseUser = if (isLogin) {

            // Existing account login
            auth.signInWithEmailAndPassword(
                normalizedEmail,
                password
            ).await().user
                ?: throw IllegalStateException(
                    "Firebase did not return an authenticated user."
                )

        } else {

            // Only students can register through the app.
            if (requestedRole != UserRole.STUDENT) {
                throw IllegalArgumentException(
                    "Staff accounts must be created by the administrator."
                )
            }

            if (name.isBlank()) {
                throw IllegalArgumentException("Full name is required.")
            }

            val result = auth.createUserWithEmailAndPassword(
                normalizedEmail,
                password
            ).await()

            val user = result.user
                ?: throw IllegalStateException(
                    "Account creation failed."
                )

            // Create the student's Firestore profile.
            try {
                firestore.collection("users")
                    .document(user.uid)
                    .set(
                        mapOf(
                            "uid" to user.uid,
                            "name" to name.trim(),
                            "email" to normalizedEmail,
                            "role" to "STUDENT",
                            "college" to college.ifBlank {
                                "Harvard University"
                            },
                            "createdAt" to System.currentTimeMillis()
                        )
                    )
                    .await()

            } catch (exception: Exception) {
                // Sign out if profile creation fails.
                // The Firebase Authentication account itself
                // is not automatically deleted.
                auth.signOut()
                throw exception
            }

            user
        }

        // Verify the Firestore profile and role.
        val profileDoc = firestore.collection("users")
            .document(firebaseUser.uid)
            .get()
            .await()

        if (!profileDoc.exists()) {
            auth.signOut()

            throw IllegalAccessException(
                "Your account exists, but its campus profile is missing. Contact the administrator."
            )
        }

        val actualRole = profileDoc.getString("role")

        val verifiedRole = when (actualRole) {
            "STUDENT" -> UserRole.STUDENT
            "STAFF" -> UserRole.STAFF

            else -> {
                auth.signOut()

                throw IllegalAccessException(
                    "Your account has no approved campus role. Contact the administrator."
                )
            }
        }

        // The Firestore role is authoritative.
        if (verifiedRole != requestedRole) {
            auth.signOut()

            throw IllegalAccessException(
                "This account is not authorized for the selected login type."
            )
        }

        return verifiedRole
    }

    fun signOut() {
        auth.signOut()
    }

    fun currentUserId(): String? {
        return auth.currentUser?.uid
    }

    fun isLoggedIn(): Boolean {
        return auth.currentUser != null
    }
}
