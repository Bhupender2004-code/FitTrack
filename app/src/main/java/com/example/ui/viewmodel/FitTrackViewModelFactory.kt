package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.FitTrackDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FitTrackRepository
import com.example.sensor.StepCounterManager

class FitTrackContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: FitTrackDatabase = FitTrackDatabase.getInstance(appContext)
    val repository: FitTrackRepository = FitTrackRepository(database)
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(appContext)
    val stepCounterManager: StepCounterManager = StepCounterManager(appContext)
}

class FitTrackViewModelFactory(
    private val container: FitTrackContainer
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(AppViewModel::class.java) ->
                AppViewModel(container.repository, container.preferencesRepository, container.stepCounterManager) as T
            modelClass.isAssignableFrom(DashboardViewModel::class.java) ->
                DashboardViewModel(container.repository, container.preferencesRepository) as T
            modelClass.isAssignableFrom(ActivityFormViewModel::class.java) ->
                ActivityFormViewModel(container.repository, container.preferencesRepository) as T
            modelClass.isAssignableFrom(WorkoutsViewModel::class.java) ->
                WorkoutsViewModel(container.repository, container.preferencesRepository) as T
            modelClass.isAssignableFrom(ProgressViewModel::class.java) ->
                ProgressViewModel(container.repository, container.preferencesRepository) as T
            modelClass.isAssignableFrom(GoalsViewModel::class.java) ->
                GoalsViewModel(container.repository, container.preferencesRepository) as T
            modelClass.isAssignableFrom(ProfileViewModel::class.java) ->
                ProfileViewModel(container.repository, container.preferencesRepository, container.stepCounterManager) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
