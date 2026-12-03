package com.example.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ScoreboardRepository
import com.example.data.ScoreboardStats
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ScoreboardViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ScoreboardRepository.getInstance(application)

    val stats: StateFlow<ScoreboardStats> = repository.statsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ScoreboardStats()
    )

    fun resetScores() {
        viewModelScope.launch {
            repository.resetAll()
        }
    }
}
