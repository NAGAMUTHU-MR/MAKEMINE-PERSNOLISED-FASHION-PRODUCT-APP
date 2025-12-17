package com.example.makemine.data

import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.tasks.await

object FirebaseHelper {
    val db = Firebase.firestore
    
    suspend inline fun <reified T : Any> addDocument(collection: String, data: T): String {
        return db.collection(collection).add(data).await().id
    }
    
    suspend inline fun <reified T : Any> getDocuments(collection: String): List<T> {
        return db.collection(collection).get().await().documents.mapNotNull { 
            it.toObject(T::class.java)
        }
    }
    
    suspend fun updateDocument(collection: String, documentId: String, data: Map<String, Any>) {
        db.collection(collection).document(documentId).update(data).await()
    }
    
    suspend fun deleteDocument(collection: String, documentId: String) {
        db.collection(collection).document(documentId).delete().await()
    }
}