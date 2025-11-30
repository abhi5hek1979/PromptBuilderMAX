package com.nswlko.promptbuildermax

import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Base64
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.security.MessageDigest

data class UiState(
    val prompt: String = "",
    val isLoading: Boolean = false,
    val currentBitmap: Bitmap? = null,
    val isNsfw: Boolean = false,
    val subjectMode: String = "Female",
    val apiKey: String = "",
    val generationMode: String = "manual",
    val history: List<String> = emptyList(),
    val theme: String = "Matrix",
    val errorMessage: String? = null,
    // --- FIX APPLIED: Added missing properties ---
    val showImageOnMainScreen: Boolean = true,
    val showSlideshowOnSetup: Boolean = true,
    val slideshowDuration: Long = 5000L,
    val slideshowTransition: String = "Crossfade"
)

data class GenerationResult(val prompt: String, val base64ImageData: String)

data class DynamicPromptData(
    val subjectTypeList: List<String> = PromptData.subjectTypeList,
    val femaleSubjects: List<String> = PromptData.femaleSubjects,
    val maleSubjects: List<String> = PromptData.maleSubjects,
    val nsfwSubjects: List<String> = PromptData.nsfwSubjects,
    val femaleGenderList: List<String> = PromptData.femaleGenderList,
    val maleGenderList: List<String> = PromptData.maleGenderList,
    val lookalikeList: List<String> = PromptData.lookalikeList,
    val lookalikeListNSFW: List<String> = PromptData.lookalikeListNSFW,
    val activityList: List<String> = PromptData.activityList,
    val femaleActivityList: List<String> = PromptData.femaleActivityList,
    val maleActivityList: List<String> = PromptData.maleActivityList,
    val nsfwActivityList: List<String> = PromptData.nsfwActivityList,
    val expressionList: List<String> = PromptData.expressionList,
    val femaleExpressionList: List<String> = PromptData.femaleExpressionList,
    val maleExpressionList: List<String> = PromptData.maleExpressionList,
    val nsfwExpressionList: List<String> = PromptData.nsfwExpressionList,
    val bodyTypeList: List<String> = PromptData.bodyTypeList,
    val femaleBodyTypeList: List<String> = PromptData.femaleBodyTypeList,
    val maleBodyTypeList: List<String> = PromptData.maleBodyTypeList,
    val nsfwBodyTypeList: List<String> = PromptData.nsfwBodyTypeList,
    val faceTypeList: List<String> = PromptData.faceTypeList,
    val hairStyleList: List<String> = PromptData.hairStyleList,
    val femaleHairStyleList: List<String> = PromptData.femaleHairStyleList,
    val maleHairStyleList: List<String> = PromptData.maleHairStyleList,
    val eyeColorList: List<String> = PromptData.eyeColorList,
    val breastTypeList: List<String> = PromptData.breastTypeList,
    val nsfwBreastList: List<String> = PromptData.nsfwBreastList,
    val nippleTypeList: List<String> = PromptData.nippleTypeList,
    val nippleShapeList: List<String> = PromptData.nippleShapeList,
    val vaginaTypeList: List<String> = PromptData.vaginaTypeList,
    val vaginaShapeList: List<String> = PromptData.vaginaShapeList,
    val pelvisList: List<String> = PromptData.pelvisList,
    val femalePelvisList: List<String> = PromptData.femalePelvisList,
    val malePelvisList: List<String> = PromptData.malePelvisList,
    val headJewelleryList: List<String> = PromptData.headJewelleryList,
    val earJewelleryList: List<String> = PromptData.earJewelleryList,
    val neckJewelleryList: List<String> = PromptData.neckJewelleryList,
    val armJewelleryList: List<String> = PromptData.armJewelleryList,
    val handJewelleryList: List<String> = PromptData.handJewelleryList,
    val maleUpperBody: List<String> = PromptData.maleUpperBody,
    val femaleUpperBody: List<String> = PromptData.femaleUpperBody,
    val femaleUpperBodyNSFW: List<String> = PromptData.femaleUpperBodyNSFW,
    val maleLowerBody: List<String> = PromptData.maleLowerBody,
    val femaleLowerBody: List<String> = PromptData.femaleLowerBody,
    val femaleLowerBodyNSFW: List<String> = PromptData.femaleLowerBodyNSFW,
    val maleFootwearList: List<String> = PromptData.maleFootwearList,
    val femaleFootwearList: List<String> = PromptData.femaleFootwearList,
    val styleList: List<String> = PromptData.styleList,
    val effectList: List<String> = PromptData.effectList,
    val nsfwEffectList: List<String> = PromptData.nsfwEffectList,
    val backgrounds: List<String> = PromptData.backgrounds,
    val shotList: List<String> = PromptData.shotList,
    val subjectPositionList: List<String> = PromptData.subjectPositionList,
    val cameraLensList: List<String> = PromptData.cameraLensList,
    val lightingList: List<String> = PromptData.lightingList,
    val qualityList: List<String> = PromptData.qualityList,
    val handPositionList: List<String> = PromptData.handPositionList,
    val aspectRatioList: List<String> = PromptData.aspectRatioList
)

class MainViewModel(
    application: Application,
    private val prefsHelper: PrefsHelper
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(UiState())
    val uiState = _uiState.asStateFlow()

    private val _promptData = MutableStateFlow(DynamicPromptData())
    val promptData = _promptData.asStateFlow()

    val selections = mutableStateMapOf<String, String>()
    val generationGallery = mutableStateListOf<GenerationResult>()
    val loadedFileNames = mutableStateMapOf<String, String>()

    init {
        prefsHelper.load(this)
    }

    fun setTheme(theme: String) { _uiState.update { it.copy(theme = theme) }; prefsHelper.save(this) }
    fun setNsfw(enabled: Boolean) { _uiState.update { it.copy(isNsfw = enabled) }; prefsHelper.save(this) }
    fun setSubjectMode(mode: String) { _uiState.update { it.copy(subjectMode = mode) }; prefsHelper.save(this) }
    fun setGenerationMode(mode: String) { _uiState.update { it.copy(generationMode = mode) }; prefsHelper.save(this) }
    fun setApiKey(key: String) { _uiState.update { it.copy(apiKey = key) }; prefsHelper.save(this) }
    fun clearApiKey() { _uiState.update { it.copy(apiKey = "") }; prefsHelper.save(this) }
    fun updateSelection(key: String, value: String) { selections[key] = value; prefsHelper.save(this) }
    fun updatePromptText(text: String) { _uiState.update { it.copy(prompt = text) } }
    fun clearErrorMessage() { _uiState.update { it.copy(errorMessage = null) } }
    fun loadHistory(history: List<String>) { _uiState.update { it.copy(history = history) } }
    // --- FIX APPLIED: Added missing functions ---
    fun setShowImageOnMainScreen(show: Boolean) { _uiState.update { it.copy(showImageOnMainScreen = show) }; prefsHelper.save(this) }
    fun setShowSlideshowOnSetup(show: Boolean) { _uiState.update { it.copy(showSlideshowOnSetup = show) }; prefsHelper.save(this) }
    fun setSlideshowDuration(duration: Long) { _uiState.update { it.copy(slideshowDuration = duration) }; prefsHelper.save(this) }
    fun setSlideshowTransition(transition: String) { _uiState.update { it.copy(slideshowTransition = transition) }; prefsHelper.save(this) }
    
    private fun addToHistory(prompt: String) {
        if (prompt.isBlank()) return
        val currentHistory = _uiState.value.history.toMutableList()
        if (currentHistory.isNotEmpty() && currentHistory.first() == prompt) return
        currentHistory.add(0, prompt)
        if (currentHistory.size > 50) currentHistory.removeLast()
        _uiState.update { it.copy(history = currentHistory) }
        prefsHelper.save(this)
    }
    fun clearHistory() { _uiState.update { it.copy(history = emptyList()) }; prefsHelper.save(this) }
    fun deleteHistoryItem(index: Int) {
        val currentHistory = _uiState.value.history.toMutableList()
        if (index in currentHistory.indices) {
            currentHistory.removeAt(index)
            _uiState.update { it.copy(history = currentHistory) }
            prefsHelper.save(this)
        }
    }
    fun loadPromptData(data: DynamicPromptData) {
        _promptData.value = data
    }

    private fun calculateFileSignature(inputStream: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(1024)
        var bytes = inputStream.read(buffer)
        while (bytes >= 0) {
            digest.update(buffer, 0, bytes)
            bytes = inputStream.read(buffer)
        }
        return digest.digest().fold("") { str, it -> str + "%02x".format(it) }
    }

    fun loadDataFromFile(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val signature = context.contentResolver.openInputStream(uri)?.use(::calculateFileSignature) 
                    ?: throw Exception("Cannot open file stream")

                if (loadedFileNames.containsKey(signature)) {
                    viewModelScope.launch(Dispatchers.Main) {
                         _uiState.update { it.copy(errorMessage = "File content already loaded.") }
                    }
                    return@launch
                }

                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    InputStreamReader(inputStream).use { reader ->
                        val type = object : TypeToken<Map<String, List<String>>>() {}.type
                        val newDataMap: Map<String, List<String>> = Gson().fromJson(reader, type)

                        _promptData.update { currentData ->
                             currentData.copy(
                                subjectTypeList = (currentData.subjectTypeList + (newDataMap["subjectTypeList"] ?: emptyList())).distinct(),
                                femaleSubjects = (currentData.femaleSubjects + (newDataMap["femaleSubjects"] ?: emptyList())).distinct(),
                                maleSubjects = (currentData.maleSubjects + (newDataMap["maleSubjects"] ?: emptyList())).distinct(),
                                nsfwSubjects = (currentData.nsfwSubjects + (newDataMap["nsfwSubjects"] ?: emptyList())).distinct(),
                                femaleGenderList = (currentData.femaleGenderList + (newDataMap["femaleGenderList"] ?: emptyList())).distinct(),
                                maleGenderList = (currentData.maleGenderList + (newDataMap["maleGenderList"] ?: emptyList())).distinct(),
                                lookalikeList = (currentData.lookalikeList + (newDataMap["lookalikeList"] ?: emptyList())).distinct(),
                                lookalikeListNSFW = (currentData.lookalikeListNSFW + (newDataMap["lookalikeListNSFW"] ?: emptyList())).distinct(),
                                activityList = (currentData.activityList + (newDataMap["activityList"] ?: emptyList())).distinct(),
                                femaleActivityList = (currentData.femaleActivityList + (newDataMap["femaleActivityList"] ?: emptyList())).distinct(),
                                maleActivityList = (currentData.maleActivityList + (newDataMap["maleActivityList"] ?: emptyList())).distinct(),
                                nsfwActivityList = (currentData.nsfwActivityList + (newDataMap["nsfwActivityList"] ?: emptyList())).distinct(),
                                expressionList = (currentData.expressionList + (newDataMap["expressionList"] ?: emptyList())).distinct(),
                                femaleExpressionList = (currentData.femaleExpressionList + (newDataMap["femaleExpressionList"] ?: emptyList())).distinct(),
                                maleExpressionList = (currentData.maleExpressionList + (newDataMap["maleExpressionList"] ?: emptyList())).distinct(),
                                nsfwExpressionList = (currentData.nsfwExpressionList + (newDataMap["nsfwExpressionList"] ?: emptyList())).distinct(),
                                bodyTypeList = (currentData.bodyTypeList + (newDataMap["bodyTypeList"] ?: emptyList())).distinct(),
                                femaleBodyTypeList = (currentData.femaleBodyTypeList + (newDataMap["femaleBodyTypeList"] ?: emptyList())).distinct(),
                                maleBodyTypeList = (currentData.maleBodyTypeList + (newDataMap["maleBodyTypeList"] ?: emptyList())).distinct(),
                                nsfwBodyTypeList = (currentData.nsfwBodyTypeList + (newDataMap["nsfwBodyTypeList"] ?: emptyList())).distinct(),
                                faceTypeList = (currentData.faceTypeList + (newDataMap["faceTypeList"] ?: emptyList())).distinct(),
                                hairStyleList = (currentData.hairStyleList + (newDataMap["hairStyleList"] ?: emptyList())).distinct(),
                                femaleHairStyleList = (currentData.femaleHairStyleList + (newDataMap["femaleHairStyleList"] ?: emptyList())).distinct(),
                                maleHairStyleList = (currentData.maleHairStyleList + (newDataMap["maleHairStyleList"] ?: emptyList())).distinct(),
                                eyeColorList = (currentData.eyeColorList + (newDataMap["eyeColorList"] ?: emptyList())).distinct(),
                                breastTypeList = (currentData.breastTypeList + (newDataMap["breastTypeList"] ?: emptyList())).distinct(),
                                nsfwBreastList = (currentData.nsfwBreastList + (newDataMap["nsfwBreastList"] ?: emptyList())).distinct(),
                                nippleTypeList = (currentData.nippleTypeList + (newDataMap["nippleTypeList"] ?: emptyList())).distinct(),
                                nippleShapeList = (currentData.nippleShapeList + (newDataMap["nippleShapeList"] ?: emptyList())).distinct(),
                                vaginaTypeList = (currentData.vaginaTypeList + (newDataMap["vaginaTypeList"] ?: emptyList())).distinct(),
                                vaginaShapeList = (currentData.vaginaShapeList + (newDataMap["vaginaShapeList"] ?: emptyList())).distinct(),
                                pelvisList = (currentData.pelvisList + (newDataMap["pelvisList"] ?: emptyList())).distinct(),
                                femalePelvisList = (currentData.femalePelvisList + (newDataMap["femalePelvisList"] ?: emptyList())).distinct(),
                                malePelvisList = (currentData.malePelvisList + (newDataMap["malePelvisList"] ?: emptyList())).distinct(),
                                headJewelleryList = (currentData.headJewelleryList + (newDataMap["headJewelleryList"] ?: emptyList())).distinct(),
                                earJewelleryList = (currentData.earJewelleryList + (newDataMap["earJewelleryList"] ?: emptyList())).distinct(),
                                neckJewelleryList = (currentData.neckJewelleryList + (newDataMap["neckJewelleryList"] ?: emptyList())).distinct(),
                                armJewelleryList = (currentData.armJewelleryList + (newDataMap["armJewelleryList"] ?: emptyList())).distinct(),
                                handJewelleryList = (currentData.handJewelleryList + (newDataMap["handJewelleryList"] ?: emptyList())).distinct(),
                                maleUpperBody = (currentData.maleUpperBody + (newDataMap["maleUpperBody"] ?: emptyList())).distinct(),
                                femaleUpperBody = (currentData.femaleUpperBody + (newDataMap["femaleUpperBody"] ?: emptyList())).distinct(),
                                femaleUpperBodyNSFW = (currentData.femaleUpperBodyNSFW + (newDataMap["femaleUpperBodyNSFW"] ?: emptyList())).distinct(),
                                maleLowerBody = (currentData.maleLowerBody + (newDataMap["maleLowerBody"] ?: emptyList())).distinct(),
                                femaleLowerBody = (currentData.femaleLowerBody + (newDataMap["femaleLowerBody"] ?: emptyList())).distinct(),
                                femaleLowerBodyNSFW = (currentData.femaleLowerBodyNSFW + (newDataMap["femaleLowerBodyNSFW"] ?: emptyList())).distinct(),
                                maleFootwearList = (currentData.maleFootwearList + (newDataMap["maleFootwearList"] ?: emptyList())).distinct(),
                                femaleFootwearList = (currentData.femaleFootwearList + (newDataMap["femaleFootwearList"] ?: emptyList())).distinct(),
                                styleList = (currentData.styleList + (newDataMap["styleList"] ?: emptyList())).distinct(),
                                effectList = (currentData.effectList + (newDataMap["effectList"] ?: emptyList())).distinct(),
                                nsfwEffectList = (currentData.nsfwEffectList + (newDataMap["nsfwEffectList"] ?: emptyList())).distinct(),
                                backgrounds = (currentData.backgrounds + (newDataMap["backgrounds"] ?: emptyList())).distinct(),
                                shotList = (currentData.shotList + (newDataMap["shotList"] ?: emptyList())).distinct(),
                                subjectPositionList = (currentData.subjectPositionList + (newDataMap["subjectPositionList"] ?: emptyList())).distinct(),
                                cameraLensList = (currentData.cameraLensList + (newDataMap["cameraLensList"] ?: emptyList())).distinct(),
                                lightingList = (currentData.lightingList + (newDataMap["lightingList"] ?: emptyList())).distinct(),
                                qualityList = (currentData.qualityList + (newDataMap["qualityList"] ?: emptyList())).distinct(),
                                handPositionList = (currentData.handPositionList + (newDataMap["handPositionList"] ?: emptyList())).distinct(),
                                aspectRatioList = (currentData.aspectRatioList + (newDataMap["aspectRatioList"] ?: emptyList())).distinct()
                            )
                        }
                        val filename = uri.pathSegments.lastOrNull() ?: "Unknown File"
                        loadedFileNames[signature] = filename
                        prefsHelper.save(this@MainViewModel)
                        _uiState.update { it.copy(errorMessage = "$filename loaded successfully!") }
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Error loading file: ${e.message}") }
            }
        }
    }

    fun resetToDefaultData() {
        _promptData.value = DynamicPromptData()
        loadedFileNames.clear()
        generationGallery.clear()
        prefsHelper.save(this)
    }
    
    fun generatePromptString() {
        clearErrorMessage()
        val selections = selections
        val state = _uiState.value
        val data = _promptData.value
        val usedValues = mutableSetOf<String>()

        fun getVal(key: String, list: List<String> = emptyList()): String {
            val value = if (state.generationMode == "random") {
                list.filter { it != "-None-" && it != "-Finish-" && it != "-NSFW_SEPARATOR-" }.randomOrNull()
            } else {
                selections[key]?.takeIf { it.isNotBlank() && it != "-None-" }
            }
            return value?.let { if (usedValues.add(it.lowercase())) it else "" } ?: ""
        }
        
        fun combine(base: List<String>, nsfw: List<String>): List<String> = if (state.isNsfw) (base + listOf("-NSFW_SEPARATOR-") + nsfw) else base

        val isScenery = state.subjectMode == "Scenery"
        val finalPrompt = StringBuilder()

        if (isScenery) {
            val type = getVal("type", data.subjectTypeList)
            val bg = getVal("bg", data.backgrounds)
            val light = getVal("light", data.lightingList)
            val style = getVal("style", data.styleList)
            val quality = getVal("quality", data.qualityList)
            val techStack = listOf(
                getVal("shot", data.shotList),
                getVal("lens", data.cameraLensList),
                getVal("fx", combine(data.effectList, data.nsfwEffectList))
            ).filter { it.isNotEmpty() }.joinToString(", ")

            if (type.isNotEmpty()) finalPrompt.append("$type ")
            finalPrompt.append(bg)
            if (light.isNotEmpty()) finalPrompt.append(", the image has a $light")
            if (techStack.isNotEmpty()) finalPrompt.append(". $techStack")
            if (style.isNotEmpty()) finalPrompt.append(" which is $style")
            if (quality.isNotEmpty()) finalPrompt.append(". The image is in $quality")

        } else {
            val activeSubjectList = if (state.subjectMode == "Female") combine(data.femaleSubjects, data.nsfwSubjects) else data.maleSubjects
            val activeGenderList = if (state.subjectMode == "Female") data.femaleGenderList else data.maleGenderList
            val activeActivityList = if (state.subjectMode == "Female") combine(data.femaleActivityList, data.nsfwActivityList) else data.maleActivityList
            val activeExpressionList = if (state.subjectMode == "Female") combine(data.femaleExpressionList, data.nsfwExpressionList) else data.maleExpressionList
            val activeBodyTypeList = if (state.subjectMode == "Female") combine(data.femaleBodyTypeList, data.nsfwBodyTypeList) else data.maleBodyTypeList
            val activeHairStyleList = if (state.subjectMode == "Female") data.femaleHairStyleList else data.maleHairStyleList
            val activePelvisList = if (state.subjectMode == "Female") data.femalePelvisList else data.malePelvisList
            val activeUpperBodyList = if (state.subjectMode == "Female") combine(data.femaleUpperBody, data.femaleUpperBodyNSFW) else data.maleUpperBody
            val activeLowerBodyList = if (state.subjectMode == "Female") combine(data.femaleLowerBody, data.femaleLowerBodyNSFW) else data.maleLowerBody
            val activeFootwearList = if (state.subjectMode == "Female") data.femaleFootwearList else data.maleFootwearList

            val lora = selections["lora"] ?: ""
            if (lora.isNotEmpty()) finalPrompt.append("$lora, ")
            
            val mainParts = mutableListOf<String>()
            getVal("type", data.subjectTypeList).takeIf { it.isNotEmpty() }?.let { mainParts.add(it) }
            val sub = getVal("subject", activeSubjectList)
            val gen = getVal("gender", activeGenderList)
            val look = if (state.generationMode != "random") getVal("lookalike", combine(data.lookalikeList, data.lookalikeListNSFW)) else ""
            
            val subjectAndGender = listOf(sub, gen).filter { it.isNotEmpty() }.joinToString(", ")
            if (subjectAndGender.isNotEmpty()) mainParts.add(subjectAndGender)
            
            finalPrompt.append(mainParts.joinToString(" "))

            if (look.isNotEmpty()) finalPrompt.append(" who is looking exactly like ($look)")

            val actions = mutableListOf<String>()
            getVal("activity", activeActivityList).takeIf { it.isNotEmpty() }?.let { actions.add("who is $it") }
            getVal("hands", data.handPositionList).takeIf { it.isNotEmpty() }?.let { actions.add(it) }
            getVal("expression", activeExpressionList).takeIf { it.isNotEmpty() }?.let { actions.add(it) }

            if (actions.isNotEmpty()) finalPrompt.append(if(finalPrompt.contains("who is")) ", " else " who is ").append(actions.joinToString(", "))

            val anatomy = listOfNotNull(
                getVal("body", activeBodyTypeList).takeIf { it.isNotEmpty() },
                getVal("pelvis", activePelvisList).takeIf { it.isNotEmpty() },
                getVal("face", data.faceTypeList).takeIf { it.isNotEmpty() },
                getVal("eyes", data.eyeColorList).takeIf { it.isNotEmpty() },
                getVal("hair", activeHairStyleList).takeIf { it.isNotEmpty() },
                if (state.isNsfw && state.subjectMode == "Female") getVal("breasts", combine(data.breastTypeList, data.nsfwBreastList)).takeIf { it.isNotEmpty() } else null,
                if (state.isNsfw && state.subjectMode == "Female") getVal("nipples", data.nippleTypeList).takeIf { it.isNotEmpty() } else null,
                if (state.isNsfw && state.subjectMode == "Female") getVal("nippleshape", data.nippleShapeList).takeIf { it.isNotEmpty() } else null,
                if (state.isNsfw && state.subjectMode == "Female") getVal("vagina", data.vaginaTypeList).takeIf { it.isNotEmpty() } else null,
                if (state.isNsfw && state.subjectMode == "Female") getVal("vaginashape", data.vaginaShapeList).takeIf { it.isNotEmpty() } else null
            ).joinToString(", ")

            if (anatomy.isNotEmpty()) finalPrompt.append(". $anatomy")

            val upper = getVal("upper", activeUpperBodyList)
            val lower = getVal("lower", activeLowerBodyList)
            val feet = getVal("feet", activeFootwearList)
            if (upper.isNotEmpty() || lower.isNotEmpty() || feet.isNotEmpty()) {
                finalPrompt.append(", wearing")
                if (upper.isNotEmpty()) finalPrompt.append(" a $upper")
                if (lower.isNotEmpty()) finalPrompt.append(if (upper.isNotEmpty()) " and a $lower" else " a $lower")
                if (feet.isNotEmpty()) finalPrompt.append(if (upper.isNotEmpty() || lower.isNotEmpty()) " with $feet on foot" else " $feet on foot")
            }
            
            val accessories = listOfNotNull(
                getVal("jewel_head", data.headJewelleryList).takeIf { it.isNotEmpty() },
                getVal("jewel_ear", data.earJewelleryList).takeIf { it.isNotEmpty() },
                getVal("jewel_neck", data.neckJewelleryList).takeIf { it.isNotEmpty() },
                getVal("jewel_arm", data.armJewelleryList).takeIf { it.isNotEmpty() },
                getVal("jewel_hand", data.handJewelleryList).takeIf { it.isNotEmpty() }
            ).joinToString(", ")
            if (accessories.isNotEmpty()) finalPrompt.append(". $accessories")
            
            val pos = getVal("pos", data.subjectPositionList)
            val bg = getVal("bg", data.backgrounds)
            val light = getVal("light", data.lightingList)
            if (pos.isNotEmpty()) finalPrompt.append(", $pos")
            if (bg.isNotEmpty()) finalPrompt.append(", in a $bg")
            if (light.isNotEmpty()) finalPrompt.append(", the image has a $light")

            val style = getVal("style", data.styleList)
            val quality = getVal("quality", data.qualityList)
            val techStack = listOf(
                getVal("shot", data.shotList),
                getVal("lens", data.cameraLensList),
                getVal("fx", combine(data.effectList, data.nsfwEffectList))
            ).filter { it.isNotEmpty() }.joinToString(", ")
            if (techStack.isNotEmpty()) finalPrompt.append(". $techStack")
            if (style.isNotEmpty()) finalPrompt.append(" which is $style")
            if (quality.isNotEmpty()) finalPrompt.append(". The image is in $quality")
        }

        val finalOutput = cleanPrompt(finalPrompt.toString())
        _uiState.update { it.copy(prompt = finalOutput) }
        addToHistory(finalOutput)
    }

    private fun cleanPrompt(input: String): String {
        if (input.isBlank()) return ""
        var s = input.replace("\\s+,".toRegex(), ",")
            .replace("\\s+\\.".toRegex(), ".")
            .replace("\\.{2,}".toRegex(), ".")
            .replace(",\\s*,".toRegex(), ",")
            .replace(",([^\\s])".toRegex(), ", $1")
            .replace("\\.([^\\s])".toRegex(), ". $1")
            .trim()
        return s.takeIf { it.isNotEmpty() }?.replaceFirstChar { it.uppercase() } ?: ""
    }
    
    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, format: String) {
        val filename = "gemini-visual-${System.currentTimeMillis()}.${format.lowercase()}"
        val mimeType = if (format.lowercase() == "jpg") "image/jpeg" else "image/png"
        val compressFormat = if (format.lowercase() == "jpg") Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/PromptBuilderMAX")
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                }

                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)

                uri?.let {
                    val outputStream: OutputStream? = resolver.openOutputStream(it)
                    outputStream?.use { stream ->
                        bitmap.compress(compressFormat, 95, stream)
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        contentValues.clear()
                        contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                        resolver.update(it, contentValues, null, null)
                    }
                    
                    viewModelScope.launch(Dispatchers.Main) {
                        _uiState.update { state -> state.copy(errorMessage = "Image saved to Gallery") }
                    }
                } ?: throw Exception("MediaStore URI was null")
            } catch (e: Exception) {
                viewModelScope.launch(Dispatchers.Main) {
                     _uiState.update { state -> state.copy(errorMessage = "Failed to save image: ${e.message}") }
                }
            }
        }
    }

    fun generateImage() {
        clearErrorMessage()
        val rawApiKey = _uiState.value.apiKey
        if (rawApiKey.isBlank()) {
            _uiState.update { it.copy(errorMessage = "API Key is required to visualize.") }
            return
        }
        val rawPrompt = _uiState.value.prompt
        if (rawPrompt.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please generate a prompt first.") }
            return
        }
        val apiKey = rawApiKey.replace("[^\\x00-\\x7F]".toRegex(), "").trim()
        val arValue = selections["aspectratio"] ?: "1:1 (Square)"
        var arInstructions = "Format: Square 1:1 aspect ratio."
        var widthHint = ""
        if (arValue.contains("16:9")) { arInstructions = "Format: Wide angle 16:9 aspect ratio, panoramic cinematic view."; widthHint = "widescreen"; }
        else if (arValue.contains("9:16")) { arInstructions = "Format: Vertical 9:16 aspect ratio, tall portrait mode."; widthHint = "tall"; }
        else if (arValue.contains("4:3")) arInstructions = "Format: 4:3 standard aspect ratio."
        else if (arValue.contains("3:2")) arInstructions = "Format: 3:2 photography aspect ratio."
        val fullPrompt = "$arInstructions Capture a high-quality $widthHint photograph of: $rawPrompt. Camera settings: 35mm lens, f/1.8, 8k resolution, natural lighting. Style: Photorealistic, cinematic, highly detailed. IMPORTANT: The image must look like a real photo, NOT a 3D render."
        _uiState.update { it.copy(isLoading = true) }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val config = GenerationConfig(responseModalities = listOf("IMAGE"))
                val request = GeminiApiRequest(
                    contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = fullPrompt)))),
                    generationConfig = config
                )
                
                val modelName = "gemini-2.5-flash-image"
                val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$apiKey"

                val response = GeminiNetwork.api.generateImage(url, request)

                val firstPart = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()
                if (firstPart?.inlineData != null) {
                    val base64Data = firstPart.inlineData.data
                    val decodedBytes = Base64.decode(base64Data, Base64.DEFAULT)
                    val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                    
                    val newResult = GenerationResult(prompt = rawPrompt, base64ImageData = base64Data)
                    generationGallery.add(0, newResult)
                    if (generationGallery.size > 50) {
                        generationGallery.removeLast()
                    }
                    prefsHelper.save(this@MainViewModel)

                    viewModelScope.launch(Dispatchers.Main) {
                        _uiState.update { it.copy(currentBitmap = bitmap, isLoading = false) }
                    }
                } else {
                    val errorText = firstPart?.text ?: response.candidates?.firstOrNull()?.finishReason ?: "Server returned an empty or invalid response."
                    _uiState.update { it.copy(isLoading = false, errorMessage = "Generation Failed: $errorText") }
                }

            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Network Error: ${e.message}") }
            }
        }
    }
}
