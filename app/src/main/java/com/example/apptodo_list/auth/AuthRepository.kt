package com.example.apptodo_list.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
object AuthRepository {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    fun login(email: String, password: String, callback: (Boolean, String?) -> Unit) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { callback(it.isSuccessful, it.exception?.message) }
    }

    fun register(
        email: String,
        password: String,
        callback: (Boolean, String?) -> Unit
    ) {

        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener {

                val user = auth.currentUser

                if (user == null) {
                    callback(false, "User is null")
                    return@addOnSuccessListener
                }

                val userData = hashMapOf(
                    "uid" to user.uid,
                    "email" to email,
                    "name" to email.substringBefore("@")
                )

                db.collection("users")
                    .document(user.uid)
                    .set(userData)
                    .addOnSuccessListener {
                        callback(true, null)
                    }
                    .addOnFailureListener {
                        callback(false, it.message)
                    }
            }
            .addOnFailureListener {
                callback(false, it.message)
            }
    }

    fun logout() {
        auth.signOut()
    }

    fun isUserLoggedIn(): Boolean = auth.currentUser != null

    fun getCurrentUserId(): String = auth.currentUser?.uid ?: ""

    fun getCurrentUserEmail(): String = auth.currentUser?.email ?: ""

    fun getCurrentUserName(): String {
        val user = auth.currentUser
        return user?.displayName ?: user?.email?.substringBefore("@") ?: "User"
    }
}
