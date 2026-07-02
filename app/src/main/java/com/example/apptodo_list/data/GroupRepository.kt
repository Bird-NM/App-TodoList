package com.example.apptodo_list.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue

object GroupRepository {

    private val db = FirebaseFirestore.getInstance()
    private val groupsCollection = db.collection("groups")

    fun createGroup(
        group: Group,
        onResult: (Boolean, String?) -> Unit
    ) {
        groupsCollection.document(group.id)
            .set(group)
            .addOnCompleteListener {
                onResult(
                    it.isSuccessful,
                    it.exception?.message
                )
            }
    }

    fun getGroups(
        userId: String,
        onResult: (List<Group>, String?) -> Unit
    ) {
        groupsCollection
            .whereArrayContains("members", userId)
            .get()
            .addOnSuccessListener {

                val groups =
                    it.toObjects(Group::class.java)

                onResult(groups, null)
            }
            .addOnFailureListener {
                onResult(emptyList(), it.message)
            }
    }
    fun addMember(
        groupId: String,
        email: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()

        db.collection("users")
            .whereEqualTo("email", email)
            .get()
            .addOnSuccessListener { userDocs ->

                if (userDocs.isEmpty) {
                    onResult(false, "User not found")
                    return@addOnSuccessListener
                }

                //Document của user
                val userDoc = userDocs.documents[0]
                val userId = userDoc.id
                val userName = userDoc.getString("name") ?: "No Name"

                groupsCollection
                    .document(groupId)
                    .update(
                        hashMapOf<String, Any>(
                            "members" to FieldValue.arrayUnion(userId),
                            "memberEmails" to FieldValue.arrayUnion(email),
                            "memberNames" to FieldValue.arrayUnion(userName)
                        )
                    )
                    .addOnSuccessListener {
                        onResult(true, null)
                    }
                    .addOnFailureListener {
                        onResult(false, it.message)
                    }
            }
    }
    fun updateGroupName(groupId: String, newName: String, callback: (Boolean, String?) -> Unit) {
        db.collection("groups").document(groupId)
            .update("name", newName)
            .addOnSuccessListener { callback(true, null) }
            .addOnFailureListener { e -> callback(false, e.message) }
    }
    fun deleteGroup(groupId: String, callback: (Boolean, String?) -> Unit) {
        db.collection("groups").document(groupId)
            .delete()
            .addOnSuccessListener { callback(true, null) }
            .addOnFailureListener { e -> callback(false, e.message) }
    }
}