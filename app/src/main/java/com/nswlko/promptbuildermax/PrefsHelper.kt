package com.nswlko.promptbuildermax

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class PrefsHelper(context: Context) {
    private val prefs = context.getSharedPreferences("PromptBuilderPrefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun save(viewModel: MainViewModel) {
        val uiStateJson = gson.toJson(viewModel.uiState.value)
        val selectionsJson = gson.toJson(viewModel.selections)
        val galleryJson = gson.toJson(viewModel.generationGallery.toList())
        val dataJson = gson.toJson(viewModel.promptData.value)

        prefs.edit()
            .putString("uiState", uiStateJson)
            .putString("selections", selectionsJson)
            .putString("gallery", galleryJson)
            .putString("promptData", dataJson)
            .apply()
    }

    fun load(viewModel: MainViewModel) {
        val uiStateJson = prefs.getString("uiState", null)
        val selectionsJson = prefs.getString("selections", null)
        val galleryJson = prefs.getString("gallery", null)
        val dataJson = prefs.getString("promptData", null)

        if (uiStateJson != null) {
            val savedUiState: UiState = gson.fromJson(uiStateJson, UiState::class.java)
            viewModel.setApiKey(savedUiState.apiKey)
            viewModel.setGenerationMode(savedUiState.generationMode)
            viewModel.setNsfw(savedUiState.isNsfw)
            viewModel.setSubjectMode(savedUiState.subjectMode)
            viewModel.setTheme(savedUiState.theme)
            viewModel.loadHistory(savedUiState.history)
            viewModel.setShowImageOnMainScreen(savedUiState.showImageOnMainScreen)
            viewModel.setShowSlideshowOnSetup(savedUiState.showSlideshowOnSetup)
            viewModel.setSlideshowDuration(savedUiState.slideshowDuration)
            viewModel.setSlideshowTransition(savedUiState.slideshowTransition)
        }

        if (selectionsJson != null) {
            val type = object : TypeToken<Map<String, String>>() {}.type
            val savedSelections: Map<String, String> = gson.fromJson(selectionsJson, type)
            viewModel.selections.putAll(savedSelections)
        }
        
        if (dataJson != null) {
            val type = object : TypeToken<DynamicPromptData>() {}.type
            val savedData: DynamicPromptData = gson.fromJson(dataJson, type)
            viewModel.loadPromptData(savedData)
        }

        if (galleryJson != null) {
            val type = object : TypeToken<List<GenerationResult>>() {}.type
            val savedGallery: List<GenerationResult> = gson.fromJson(galleryJson, type)
            viewModel.generationGallery.addAll(savedGallery)
        }
    }
}
