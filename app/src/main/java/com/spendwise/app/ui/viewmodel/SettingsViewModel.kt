package com.spendwise.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spendwise.app.data.entity.Category
import com.spendwise.app.data.repository.CategoryRepository
import com.spendwise.app.util.PreferenceManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val app: Application,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    val categories: StateFlow<List<Category>> = categoryRepository.getAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentLanguage = MutableStateFlow(PreferenceManager.getLanguage(app))
    val currentLanguage: StateFlow<String> = _currentLanguage.asStateFlow()

    val isDarkMode: StateFlow<Boolean> = PreferenceManager.darkModeFlow
    val currentCurrency: StateFlow<String> = PreferenceManager.currencyFlow

    fun setLanguage(languageCode: String) {
        PreferenceManager.setLanguage(app, languageCode)
        _currentLanguage.value = languageCode
    }

    fun setDarkMode(enabled: Boolean) {
        PreferenceManager.setDarkMode(app, enabled)
    }

    fun setCurrency(currencyCode: String) {
        PreferenceManager.setCurrency(app, currencyCode)
    }

    fun addCustomCategory(name: String, colorHex: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            categoryRepository.insert(
                Category(
                    name = trimmed,
                    colorHex = colorHex,
                    isCustom = 1
                )
            )
        }
    }

    fun deleteCategory(category: Category) {
        if (category.isCustom == 0) return
        viewModelScope.launch {
            categoryRepository.delete(category)
        }
    }
}
