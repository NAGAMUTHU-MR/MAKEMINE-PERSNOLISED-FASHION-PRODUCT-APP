package com.example.makemine

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.example.makemine.data.FirebaseAuthRepository

/**
 * Application class for proper Firebase initialization
 */
class MakemineApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        try {
            Log.d("MakemineApp", "Application started - initializing Firebase")
            
            // Initialize Firebase App explicitly
            FirebaseApp.initializeApp(this)
            Log.d("MakemineApp", "Firebase App initialized successfully")
            
            // Test Firebase Auth availability
            val auth = FirebaseAuth.getInstance()
            Log.d("MakemineApp", "Firebase Auth instance available")
            
            // Initialize Firebase Auth Repository
            FirebaseAuthRepository.init()
            Log.d("MakemineApp", "Application initialization completed")
        } catch (e: Exception) {
            Log.e("MakemineApp", "Application initialization failed: ${e.message}", e)
        }
    }
}
