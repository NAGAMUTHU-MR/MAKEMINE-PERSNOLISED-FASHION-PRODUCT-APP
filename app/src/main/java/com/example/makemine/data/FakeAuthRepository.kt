package com.example.makemine.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Very simple in-memory auth repository for demo purposes.
 * Stores users in a mutable map for the lifetime of the process only.
 */
object FakeAuthRepository {
    data class User(
        var id: Int = 0,
        var username: String = "",
        var email: String = "",
        var passwordHash: String = "", // Plain for demo; DO NOT use in production
        var coins: Int = 100,
        var xp: Int = 0,
        var level: Int = 1,
        var profileImageUrl: String = "" // Firebase Storage URL for profile image
    ) {
        // No-argument constructor for Firebase deserialization
        constructor() : this(0, "", "", "", 100, 0, 1, "")
    }
    data class Producer(
        var id: Int = 0,
        var name: String = "",
        var email: String = "",
        var passwordHash: String = "",
        var phone: String? = null,
        var companyName: String? = null,
        var upiId: String? = null
    ) {
        // No-argument constructor for Firebase deserialization
        constructor() : this(0, "", "", "", null, null, null)
    }

    private val usersByUsername = mutableMapOf<String, User>() // key: usernameLower
    private val usersByEmail = mutableMapOf<String, User>()     // key: emailLower
    private var nextId = 1
    private var prefs: SharedPreferences? = null
    private const val PREFS_NAME = "auth_repo_prefs"
    private const val KEY_USERS = "users_set" // Set<String> of "emailLower|usernameLower|passwordTrim|id"
    private const val KEY_NEXT_ID = "next_id"
    private const val KEY_CURRENT_USER_ID = "current_user_id"
    // Simple producer store
    private val producersByEmail = mutableMapOf<String, Producer>() // key: emailLower
    private var nextProducerId = 1
    private const val KEY_PRODUCERS = "producers_set" // Set<String> of "emailLower|name|password|id|phone|company"
    private const val KEY_NEXT_PRODUCER_ID = "next_producer_id"
    private const val KEY_CURRENT_PRODUCER_ID = "current_producer_id"
    
    // Firebase references
    private val database = FirebaseDatabase.getInstance()
    private val usersRef = database.getReference("users")
    private val producersRef = database.getReference("producers")
    private val scope = CoroutineScope(Dispatchers.IO)

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            loadFromPrefs()
            loadFromFirebase()
        }
    }

    private fun loadFromPrefs() {
        val p = prefs ?: return
        usersByUsername.clear()
        usersByEmail.clear()
        val set = p.getStringSet(KEY_USERS, emptySet()) ?: emptySet()
        for (entry in set) {
            val parts = entry.split('|')
            if (parts.size >= 4) {
                val emailLower = parts[0]
                val usernameLower = parts[1]
                val pass = parts[2]
                val id = parts[3].toIntOrNull() ?: continue
                val user = User(id = id, username = usernameLower, email = emailLower, passwordHash = pass)
                usersByEmail[emailLower] = user
                usersByUsername[usernameLower] = user
            }
        }
        nextId = p.getInt(KEY_NEXT_ID, (usersByEmail.values.maxOfOrNull { it.id } ?: 0) + 1)
        // restore session
        _currentUserId = p.getInt(KEY_CURRENT_USER_ID, 0).takeIf { it > 0 }

        // Load producers
        producersByEmail.clear()
        val pset = p.getStringSet(KEY_PRODUCERS, emptySet()) ?: emptySet()
        for (entry in pset) {
            val parts = entry.split('|')
            if (parts.size >= 6) {
                val emailLower = parts[0]
                val name = parts[1]
                val pass = parts[2]
                val id = parts[3].toIntOrNull() ?: continue
                val phone = parts[4].ifBlank { null }
                val company = parts[5].ifBlank { null }
                val producer = Producer(id = id, name = name, email = emailLower, passwordHash = pass, phone = phone, companyName = company)
                producersByEmail[emailLower] = producer
            }
        }
        nextProducerId = p.getInt(KEY_NEXT_PRODUCER_ID, (producersByEmail.values.maxOfOrNull { it.id } ?: 0) + 1)
        _currentProducerId = p.getInt(KEY_CURRENT_PRODUCER_ID, 0).takeIf { it > 0 }
    }
    
    private fun loadFromFirebase() {
        // Load users from Firebase
        usersRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                for (child in snapshot.children) {
                    val user = child.getValue(User::class.java)
                    user?.let {
                        val emailKey = it.email.lowercase()
                        val usernameKey = it.username.lowercase()
                        usersByEmail[emailKey] = it
                        usersByUsername[usernameKey] = it
                        if (it.id >= nextId) {
                            nextId = it.id + 1
                        }
                    }
                }
                Log.d("FakeAuthRepo", "Loaded ${usersByEmail.size} users from Firebase")
            }
            
            override fun onCancelled(error: DatabaseError) {
                Log.e("FakeAuthRepo", "Failed to load users from Firebase: ${error.message}")
            }
        })
        
        // Load producers from Firebase
        producersRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                for (child in snapshot.children) {
                    val producer = child.getValue(Producer::class.java)
                    producer?.let {
                        val emailKey = it.email.lowercase()
                        producersByEmail[emailKey] = it
                        if (it.id >= nextProducerId) {
                            nextProducerId = it.id + 1
                        }
                    }
                }
                Log.d("FakeAuthRepo", "Loaded ${producersByEmail.size} producers from Firebase")
            }
            
            override fun onCancelled(error: DatabaseError) {
                Log.e("FakeAuthRepo", "Failed to load producers from Firebase: ${error.message}")
            }
        })
    }

    private fun saveToPrefs() {
        val p = prefs ?: return
        val set = usersByEmail.values.map { u ->
            "${u.email.lowercase()}|${u.username.lowercase()}|${u.passwordHash}|${u.id}"
        }.toSet()
        val pset = producersByEmail.values.map { pr ->
            "${pr.email.lowercase()}|${pr.name}|${pr.passwordHash}|${pr.id}|${pr.phone ?: ""}|${pr.companyName ?: ""}"
        }.toSet()
        p.edit()
            .putStringSet(KEY_USERS, set)
            .putInt(KEY_NEXT_ID, nextId)
            .putInt(KEY_CURRENT_USER_ID, _currentUserId ?: 0)
            .putStringSet(KEY_PRODUCERS, pset)
            .putInt(KEY_NEXT_PRODUCER_ID, nextProducerId)
            .putInt(KEY_CURRENT_PRODUCER_ID, _currentProducerId ?: 0)
            .apply()
    }
    
    private fun saveUserToFirebase(user: User) {
        scope.launch {
            try {
                usersRef.child(user.id.toString()).setValue(user).await()
                Log.d("FakeAuthRepo", "Saved user ${user.username} to Firebase")
            } catch (e: Exception) {
                Log.e("FakeAuthRepo", "Failed to save user to Firebase: ${e.message}")
            }
        }
    }
    
    private fun saveProducerToFirebase(producer: Producer) {
        scope.launch {
            try {
                producersRef.child(producer.id.toString()).setValue(producer).await()
                Log.d("FakeAuthRepo", "Saved producer ${producer.name} to Firebase")
            } catch (e: Exception) {
                Log.e("FakeAuthRepo", "Failed to save producer to Firebase: ${e.message}")
            }
        }
    }

    @Synchronized
    fun register(username: String, email: String, password: String): Result<User> {
        val usernameKey = username.trim().lowercase()
        val emailKey = email.trim().lowercase()
        if (usersByUsername.containsKey(usernameKey)) {
            return Result.failure(IllegalArgumentException("Username already exists"))
        }
        if (usersByEmail.containsKey(emailKey)) {
            return Result.failure(IllegalArgumentException("Email already exists"))
        }
        val user = User(id = nextId++, username = username.trim(), email = email.trim(), passwordHash = password.trim())
        usersByUsername[usernameKey] = user
        usersByEmail[emailKey] = user
        Log.d("FakeAuthRepo", "Registered user id=${user.id}, username='${user.username}', email='${user.email}'")
        _currentUserId = user.id
        saveToPrefs()
        saveUserToFirebase(user)
        return Result.success(user)
    }

    fun login(identifier: String, password: String): Result<User> {
        // Ensure memory maps are populated from prefs if needed
        if (usersByEmail.isEmpty() && usersByUsername.isEmpty()) {
            loadFromPrefs()
        }
        val key = identifier.trim().lowercase()
        val user = usersByEmail[key] ?: usersByUsername[key]
        return if (user == null) {
            Log.d("FakeAuthRepo", "Login failed: user not found for identifier='${identifier.trim()}'")
            Result.failure(IllegalArgumentException("Account not found"))
        } else if (user.passwordHash != password.trim()) {
            Log.d("FakeAuthRepo", "Login failed: wrong password for user '${user.username}'")
            Result.failure(IllegalArgumentException("Incorrect password"))
        } else {
            Log.d("FakeAuthRepo", "Login success for user '${user.username}'")
            _currentUserId = user.id
            saveToPrefs()
            Result.success(user)
        }
    }

    // Session
    private var _currentUserId: Int? = null
    val currentUserId: Int? get() = _currentUserId

    fun getCurrentUser(): User? {
        val id = _currentUserId ?: return null
        // usersByEmail doesn't map by id; search either map
        return usersByEmail.values.firstOrNull { it.id == id }
    }
    
    @Synchronized
    fun updateUserPassword(userId: Int, newPassword: String): Result<User> {
        val user = usersByEmail.values.firstOrNull { it.id == userId }
            ?: return Result.failure(IllegalArgumentException("User not found"))
        
        val updatedUser = user.copy(passwordHash = newPassword.trim())
        
        // Update in memory maps
        val emailKey = updatedUser.email.lowercase()
        val usernameKey = updatedUser.username.lowercase()
        usersByEmail[emailKey] = updatedUser
        usersByUsername[usernameKey] = updatedUser
        
        // Save to local preferences
        saveToPrefs()
        
        // Save to Firebase
        saveUserToFirebase(updatedUser)
        
        Log.d("FakeAuthRepo", "Password updated for user '${updatedUser.username}'")
        return Result.success(updatedUser)
    }
    
    @Synchronized
    fun updateUserProfileImage(userId: Int, imageUrl: String): Result<User> {
        val user = usersByEmail.values.firstOrNull { it.id == userId }
            ?: return Result.failure(IllegalArgumentException("User not found"))
        
        val updatedUser = user.copy(profileImageUrl = imageUrl)
        
        // Update in memory maps
        val emailKey = updatedUser.email.lowercase()
        val usernameKey = updatedUser.username.lowercase()
        usersByEmail[emailKey] = updatedUser
        usersByUsername[usernameKey] = updatedUser
        
        // Save to local preferences
        saveToPrefs()
        
        // Save to Firebase
        saveUserToFirebase(updatedUser)
        
        Log.d("FakeAuthRepo", "Profile image updated for user '${updatedUser.username}'")
        return Result.success(updatedUser)
    }

    @Synchronized
    fun updateUserName(userId: Int, newUsername: String): Result<User> {
        val user = usersByEmail.values.firstOrNull { it.id == userId }
            ?: return Result.failure(IllegalArgumentException("User not found"))
        
        // Check if new username already exists
        val newUsernameKey = newUsername.trim().lowercase()
        if (usersByUsername.containsKey(newUsernameKey) && usersByUsername[newUsernameKey]?.id != userId) {
            return Result.failure(IllegalArgumentException("Username already exists"))
        }
        
        val updatedUser = user.copy(username = newUsername.trim())
        
        // Update in memory maps
        val oldUsernameKey = user.username.lowercase()
        val emailKey = updatedUser.email.lowercase()
        val usernameKey = updatedUser.username.lowercase()
        
        // Remove old username mapping
        usersByUsername.remove(oldUsernameKey)
        
        // Add new mappings
        usersByEmail[emailKey] = updatedUser
        usersByUsername[usernameKey] = updatedUser
        
        // Save to local preferences
        saveToPrefs()
        
        // Save to Firebase
        saveUserToFirebase(updatedUser)
        
        Log.d("FakeAuthRepo", "Username updated for user '${updatedUser.username}'")
        return Result.success(updatedUser)
    }
    
    @Synchronized
    fun updateUserEmail(userId: Int, newEmail: String): Result<User> {
        val user = usersByEmail.values.firstOrNull { it.id == userId }
            ?: return Result.failure(IllegalArgumentException("User not found"))
        
        // Check if new email already exists
        val newEmailKey = newEmail.trim().lowercase()
        if (usersByEmail.containsKey(newEmailKey) && usersByEmail[newEmailKey]?.id != userId) {
            return Result.failure(IllegalArgumentException("Email already exists"))
        }
        
        val updatedUser = user.copy(email = newEmail.trim())
        
        // Update in memory maps
        val oldEmailKey = user.email.lowercase()
        val emailKey = updatedUser.email.lowercase()
        val usernameKey = updatedUser.username.lowercase()
        
        // Remove old email mapping
        usersByEmail.remove(oldEmailKey)
        
        // Add new mappings
        usersByEmail[emailKey] = updatedUser
        usersByUsername[usernameKey] = updatedUser
        
        // Save to local preferences
        saveToPrefs()
        
        // Save to Firebase
        saveUserToFirebase(updatedUser)
        
        Log.d("FakeAuthRepo", "Email updated for user '${updatedUser.username}'")
        return Result.success(updatedUser)
    }
    
    fun logout() {
        _currentUserId = null
        // Do not touch producer session on customer logout
        saveToPrefs()
    }

    fun clearAll() {
        usersByUsername.clear()
        usersByEmail.clear()
        nextId = 1
        producersByEmail.clear()
        nextProducerId = 1
        _currentProducerId = null
    }

    // Producer APIs
    @Synchronized
    fun registerProducer(name: String, email: String, password: String, phone: String? = null, company: String? = null): Result<Producer> {
        val emailKey = email.trim().lowercase()
        if (producersByEmail.containsKey(emailKey)) {
            return Result.failure(IllegalArgumentException("Producer email already exists"))
        }
        val producer = Producer(id = nextProducerId++, name = name.trim(), email = email.trim(), passwordHash = password.trim(), phone = phone, companyName = company)
        producersByEmail[emailKey] = producer
        _currentProducerId = producer.id
        saveToPrefs()
        saveProducerToFirebase(producer)
        return Result.success(producer)
    }

    fun loginProducer(email: String, password: String): Result<Producer> {
        if (producersByEmail.isEmpty()) {
            loadFromPrefs()
        }
        val key = email.trim().lowercase()
        val producer = producersByEmail[key]
            ?: producersByEmail.values.firstOrNull { it.name.trim().lowercase() == key }
        return if (producer == null) {
            Log.d("FakeAuthRepo", "Producer login failed: not found for email='${email.trim()}'")
            Result.failure(IllegalArgumentException("Producer account not found"))
        } else if (producer.passwordHash != password.trim()) {
            Log.d("FakeAuthRepo", "Producer login failed: wrong password for '${producer.name}'")
            Result.failure(IllegalArgumentException("Incorrect password"))
        } else {
            Log.d("FakeAuthRepo", "Producer login success for '${producer.name}'")
            _currentProducerId = producer.id
            saveToPrefs()
            Result.success(producer)
        }
    }

    private var _currentProducerId: Int? = null
    val currentProducerId: Int? get() = _currentProducerId

    fun getCurrentProducer(): Producer? {
        val id = _currentProducerId ?: return null
        return producersByEmail.values.firstOrNull { it.id == id }
    }

    fun updateProducer(producer: Producer) {
        val emailKey = producer.email.trim().lowercase()
        producersByEmail[emailKey] = producer
        saveToPrefs()
        saveProducerToFirebase(producer)
    }

    fun logoutProducer() {
        _currentProducerId = null
        saveToPrefs()
    }

    // Lookup helpers
    fun getProducerById(id: Int): Producer? {
        if (producersByEmail.isEmpty()) loadFromPrefs()
        return producersByEmail.values.firstOrNull { it.id == id }
    }

    fun getProducerNameById(id: Int): String? = getProducerById(id)?.name
    
    // Sync all existing local data to Firebase
    fun syncAllToFirebase() {
        scope.launch {
            try {
                Log.d("FakeAuthRepo", "Starting sync of all data to Firebase...")
                
                // Sync all users
                usersByEmail.values.forEach { user ->
                    usersRef.child(user.id.toString()).setValue(user).await()
                    Log.d("FakeAuthRepo", "Synced user: ${user.username}")
                }
                
                // Sync all producers
                producersByEmail.values.forEach { producer ->
                    producersRef.child(producer.id.toString()).setValue(producer).await()
                    Log.d("FakeAuthRepo", "Synced producer: ${producer.name}")
                }
                
                Log.d("FakeAuthRepo", "Synced ${usersByEmail.size} users and ${producersByEmail.size} producers to Firebase")
            } catch (e: Exception) {
                Log.e("FakeAuthRepo", "Failed to sync data to Firebase: ${e.message}")
            }
        }
    }
}

