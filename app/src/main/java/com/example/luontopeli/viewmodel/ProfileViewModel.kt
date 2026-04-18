package com.example.luontopeli.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.luontopeli.data.local.AppDatabase
import com.example.luontopeli.data.remote.firebase.AuthManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val authManager = AuthManager()
    private val db = AppDatabase.getDatabase(application)

    private val _currentUser = MutableStateFlow<FirebaseUser?>(FirebaseAuth.getInstance().currentUser)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val _totalSpots = MutableStateFlow(0)
    val totalSpots: StateFlow<Int> = _totalSpots.asStateFlow()

    private val _totalWalks = MutableStateFlow(0)
    val totalWalks: StateFlow<Int> = _totalWalks.asStateFlow()

    init {
        loadStats()
    }

    private fun loadStats() {
        // Seurataan löytöjen määrää
        viewModelScope.launch {
            db.natureSpotDao().getAllSpots().collect { spots ->
                _totalSpots.value = spots.size
            }
        }
        // Seurataan kävelylenkkien määrää
        viewModelScope.launch {
            db.walkSessionDao().getAllSessions().collect { sessions ->
                _totalWalks.value = sessions.size
            }
        }
    }

    fun signInAnonymously() {
        viewModelScope.launch {
            authManager.signInAnonymously().onSuccess {
                _currentUser.value = FirebaseAuth.getInstance().currentUser
            }
        }
    }

    fun signOut() {
        authManager.signOut()
        _currentUser.value = null
    }
}
