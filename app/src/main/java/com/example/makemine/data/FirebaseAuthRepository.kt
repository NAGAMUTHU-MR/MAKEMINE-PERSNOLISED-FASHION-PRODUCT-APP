package com.example.makemine.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.tasks.await

/**
 * Proper Firebase Authentication repository that integrates with Firebase Realtime Database
 */
object FirebaseAuthRepository {
    
    data class User(
        val uid: String = "",
        val username: String = "",
        val email: String = "",
        val coins: Int = 100,
        val xp: Int = 0,
        val level: Int = 1,
        val profileImageUrl: String = ""
    )
    
    data class Producer(
        val uid: String = "",
        val name: String = "",
        val email: String = "",
        val phone: String? = null,
        val companyName: String? = null,
        val upiId: String? = null
    )
    
    private val auth = FirebaseAuth.getInstance()
    private val database = FirebaseDatabase.getInstance()
    private val usersRef = database.getReference("users")
    private val producersRef = database.getReference("producers")
    
    // Current user state
    private var _currentUser: User? = null
    private var _currentProducer: Producer? = null
    
    val currentUser: User? get() = _currentUser
    val currentProducer: Producer? get() = _currentProducer
    
    fun init() {
        try {
            Log.d("FirebaseAuthRepo", "Starting Firebase Auth initialization")
            
            // Test Firebase Auth availability
            FirebaseAuth.getInstance()
            Log.d("FirebaseAuthRepo", "Firebase Auth instance available")
            
            // Test Firebase Database availability
            FirebaseDatabase.getInstance()
            Log.d("FirebaseAuthRepo", "Firebase Database instance available")
            
            // Set up auth state listener
            auth.addAuthStateListener { firebaseAuth ->
                val firebaseUser = firebaseAuth.currentUser
                if (firebaseUser != null) {
                    Log.d("FirebaseAuthRepo", "User authenticated: ${firebaseUser.uid}")
                    // Check if this is a producer by trying to load producer data first
                    loadProducerData(firebaseUser.uid)
                    loadUserData(firebaseUser.uid)
                } else {
                    Log.d("FirebaseAuthRepo", "User signed out")
                    _currentUser = null
                    _currentProducer = null
                }
            }
            Log.d("FirebaseAuthRepo", "Firebase Auth initialized successfully")
        } catch (e: Exception) {
            Log.e("FirebaseAuthRepo", "Failed to initialize Firebase Auth: ${e.message}", e)
            // Don't throw exception - let the app continue
        }
    }
    
    private fun loadProducerData(uid: String) {
        producersRef.child(uid).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val producer = snapshot.getValue(Producer::class.java)
                producer?.let {
                    _currentProducer = it
                    Log.d("FirebaseAuthRepo", "Loaded producer data for: ${it.name}")
                }
            }
            
            override fun onCancelled(error: DatabaseError) {
                Log.e("FirebaseAuthRepo", "Failed to load producer data: ${error.message}")
            }
        })
    }
    
    private fun loadUserData(uid: String) {
        usersRef.child(uid).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val user = snapshot.getValue(User::class.java)
                user?.let {
                    _currentUser = it
                    Log.d("FirebaseAuthRepo", "Loaded user data for: ${it.username}")
                }
            }
            
            override fun onCancelled(error: DatabaseError) {
                Log.e("FirebaseAuthRepo", "Failed to load user data: ${error.message}")
            }
        })
    }
    
    suspend fun registerUser(username: String, email: String, password: String): Result<User> {
        return try {
            Log.d("FirebaseAuthRepo", "Attempting registration for email: $email")
            
            // Create Firebase Auth user
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            val firebaseUser = authResult.user ?: return Result.failure(Exception("Failed to create user account"))
            
            // Update display name
            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(username)
                .build()
            firebaseUser.updateProfile(profileUpdates).await()
            
            // Create user data in database
            val user = User(
                uid = firebaseUser.uid,
                username = username.trim(),
                email = email.trim(),
                coins = 100,
                xp = 0,
                level = 1
            )
            
            usersRef.child(firebaseUser.uid).setValue(user).await()
            _currentUser = user
            
            Log.d("FirebaseAuthRepo", "User registered successfully: ${user.username}")
            Result.success(user)
            
        } catch (e: Exception) {
            Log.e("FirebaseAuthRepo", "User registration failed: ${e.message}", e)
            
            // Check for specific Firebase errors
            val errorMessage = when {
                e.message?.contains("configuration not found") == true -> {
                    "Firebase configuration error. Please check if email/password authentication is enabled in Firebase console."
                }
                e.message?.contains("email address is already") == true -> {
                    "Email address is already in use. Please use a different email or try logging in."
                }
                e.message?.contains("weak password") == true -> {
                    "Password is too weak. Please choose a stronger password."
                }
                e.message?.contains("invalid email") == true -> {
                    "Invalid email address format."
                }
                else -> {
                    "Registration failed: ${e.message}"
                }
            }
            
            Result.failure(Exception(errorMessage))
        }
    }
    
    suspend fun loginUser(email: String, password: String): Result<User> {
        return try {
            Log.d("FirebaseAuthRepo", "Attempting login for email: $email")
            
            // Check if email/password auth is available
            val auth = FirebaseAuth.getInstance()
            Log.d("FirebaseAuthRepo", "Firebase Auth available, attempting sign in")
            
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            val firebaseUser = authResult.user ?: return Result.failure(Exception("Login failed: No user returned"))
            
            Log.d("FirebaseAuthRepo", "User authenticated: ${firebaseUser.uid}")
            
            // User data will be loaded by the auth state listener
            Result.success(_currentUser ?: User(uid = firebaseUser.uid, email = firebaseUser.email ?: ""))
            
        } catch (e: Exception) {
            Log.e("FirebaseAuthRepo", "User login failed: ${e.message}", e)
            
            // Check for specific Firebase errors
            val errorMessage = when {
                e.message?.contains("configuration not found") == true -> {
                    "Firebase configuration error. Please check if email/password authentication is enabled in Firebase console."
                }
                e.message?.contains("no user record") == true -> {
                    "User not found. Please check your email or sign up first."
                }
                e.message?.contains("password is invalid") == true -> {
                    "Invalid password. Please try again."
                }
                e.message?.contains("malformed or expired") == true -> {
                    "Authentication credentials are malformed or expired. Please try logging in again or reset your password."
                }
                e.message?.contains("user-disabled") == true -> {
                    "This account has been disabled. Please contact support."
                }
                e.message?.contains("user-not-found") == true -> {
                    "User not found. Please check your email or sign up first."
                }
                e.message?.contains("wrong-password") == true -> {
                    "Incorrect password. Please try again."
                }
                e.message?.contains("invalid-email") == true -> {
                    "Invalid email format. Please check your email address."
                }
                else -> {
                    "Login failed: ${e.message}"
                }
            }
            
            Result.failure(Exception(errorMessage))
        }
    }
    
    suspend fun registerProducer(name: String, email: String, password: String, phone: String? = null, company: String? = null): Result<Producer> {
        return try {
            // Create Firebase Auth user
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            val firebaseUser = authResult.user ?: return Result.failure(Exception("Failed to create producer account"))
            
            // Update display name
            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(name)
                .build()
            firebaseUser.updateProfile(profileUpdates).await()
            
            // Create producer data in database
            val producer = Producer(
                uid = firebaseUser.uid,
                name = name.trim(),
                email = email.trim(),
                phone = phone,
                companyName = company
            )
            
            producersRef.child(firebaseUser.uid).setValue(producer).await()
            
            Log.d("FirebaseAuthRepo", "Producer registered successfully: ${producer.name}")
            Result.success(producer)
            
        } catch (e: Exception) {
            Log.e("FirebaseAuthRepo", "Producer registration failed: ${e.message}")
            Result.failure(e)
        }
    }
    
    suspend fun loginProducer(email: String, password: String): Result<Producer> {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            val firebaseUser = authResult.user ?: return Result.failure(Exception("Producer login failed"))
            
            // Producer data will be loaded by the auth state listener
            Log.d("FirebaseAuthRepo", "Producer logged in successfully: ${firebaseUser.email}")
            Result.success(Producer(uid = firebaseUser.uid, email = firebaseUser.email ?: ""))
            
        } catch (e: Exception) {
            Log.e("FirebaseAuthRepo", "Producer login failed: ${e.message}")
            Result.failure(e)
        }
    }
    
    fun logout() {
        auth.signOut()
        _currentUser = null
        Log.d("FirebaseAuthRepo", "User signed out")
    }
    
    suspend fun updateUserProfile(username: String? = null, profileImageUrl: String? = null): Result<User> {
        val user = _currentUser ?: return Result.failure(Exception("No user logged in"))
        val firebaseUser = auth.currentUser ?: return Result.failure(Exception("No Firebase user"))
        
        return try {
            // Update Firebase Auth profile if username changed
            username?.let {
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(it)
                    .build()
                firebaseUser.updateProfile(profileUpdates).await()
            }
            
            // Update user data in database
            val updatedUser = user.copy(
                username = username ?: user.username,
                profileImageUrl = profileImageUrl ?: user.profileImageUrl
            )
            
            usersRef.child(user.uid).setValue(updatedUser).await()
            _currentUser = updatedUser
            
            Log.d("FirebaseAuthRepo", "User profile updated successfully")
            Result.success(updatedUser)
            
        } catch (e: Exception) {
            Log.e("FirebaseAuthRepo", "Profile update failed: ${e.message}")
            Result.failure(e)
        }
    }
    
    suspend fun updateProducer(
        name: String? = null,
        phone: String? = null,
        companyName: String? = null,
        upiId: String? = null
    ): Result<Producer> {
        val producer = _currentProducer ?: return Result.failure(Exception("No producer logged in"))
        
        return try {
            // Update producer data in database
            val updatedProducer = producer.copy(
                name = name ?: producer.name,
                phone = phone ?: producer.phone,
                companyName = companyName ?: producer.companyName,
                upiId = upiId ?: producer.upiId
            )
            
            producersRef.child(producer.uid).setValue(updatedProducer).await()
            _currentProducer = updatedProducer
            
            Log.d("FirebaseAuthRepo", "Producer profile updated successfully")
            Result.success(updatedProducer)
            
        } catch (e: Exception) {
            Log.e("FirebaseAuthRepo", "Producer profile update failed: ${e.message}")
            Result.failure(e)
        }
    }
}
