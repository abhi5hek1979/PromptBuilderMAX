package com.nswlko.promptbuildermax

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Base64
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.isEmpty
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.graphics.values
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.accompanist.systemuicontroller.rememberSystemUiController
import kotlinx.coroutines.delay
import java.io.ByteArrayOutputStream
import kotlin.text.isNotEmpty
import kotlin.text.lowercase
import kotlin.text.toList

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val prefsHelper = remember { PrefsHelper(context) }
            val factory = MainViewModelFactory(application, prefsHelper)
            val viewModel: MainViewModel = viewModel(factory = factory)
            val uiState by viewModel.uiState.collectAsState()

            val selectedTheme = AppThemes.find { it.name.equals(uiState.theme, ignoreCase = true) } ?: AppThemes.first()
            val primaryColor = if (uiState.isNsfw) selectedTheme.nsfwColor else selectedTheme.sfwColor
            val backgroundColor = if (uiState.isNsfw) selectedTheme.nsfwPageBg else selectedTheme.sfwPageBg
            val colors = generateColorScheme(primaryColor, backgroundColor)

            val systemUiController = rememberSystemUiController()
            SideEffect {
                systemUiController.setSystemBarsColor(color = colors.background)
            }

            MaterialTheme(colorScheme = colors) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        MainNavigator(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun textFieldColors() = TextFieldDefaults.colors(
    unfocusedContainerColor = Color.Transparent,
    focusedContainerColor = Color.Transparent,
    unfocusedIndicatorColor = MaterialTheme.colorScheme.surfaceVariant,
    focusedIndicatorColor = MaterialTheme.colorScheme.primary,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = Color.Gray,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.LightGray
)

@Composable
fun MainNavigator(viewModel: MainViewModel) {
    var currentScreen by remember { mutableStateOf("setup") }
    var editingGenerationResult: GenerationResult? by remember { mutableStateOf(null) }

    val uiState by viewModel.uiState.collectAsState()
    val promptData by viewModel.promptData.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        var count = 0
        try {
            val fields = promptData.javaClass.declaredFields
            for (field in fields) {
                field.isAccessible = true
                val value = field.get(promptData)
                if (value is List<*>) {
                    if (value.size > 1) count += value.size
                }
            }
        } catch (e: Exception) { }
        val dataStatus = if (count > 20) "Loaded ($count items)" else "Default"
        val keyStatus = if (uiState.apiKey.isNotBlank()) "Stored" else "Empty"
        Toast.makeText(context, "Data: $dataStatus | Key: $keyStatus", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearErrorMessage()
        }
    }

    // Explicitly typed 'screen: String' to prevent inference errors
    Crossfade(targetState = currentScreen, animationSpec = tween(300)) { screen: String ->
        when (screen) {
            "setup" -> SetupScreen(
                uiState = uiState,
                viewModel = viewModel,
                onStartGenerator = { currentScreen = "app" },
                onManageData = { currentScreen = "data" }
            )
            "data" -> DataManagerScreen(
                uiState = uiState,
                viewModel = viewModel,
                onBack = { currentScreen = "setup" }
            )
            "app" -> AppScreen(
                uiState = uiState,
                viewModel = viewModel,
                onBack = { currentScreen = "setup" },
                onShowHistory = { currentScreen = "history" },
                onShowGallery = { currentScreen = "gallery" },
                onEditPrompt = { result ->
                    editingGenerationResult = result
                    currentScreen = "edit_prompt"
                }
            )
            "history" -> HistoryScreen(
                uiState = uiState,
                viewModel = viewModel,
                onBack = { currentScreen = "app" },
                onRestore = {
                    viewModel.updatePromptText(it)
                    currentScreen = "app"
                }
            )
            "gallery" -> GalleryScreen(
                viewModel = viewModel,
                onBack = { currentScreen = "app" },
                onEditPrompt = { result ->
                    editingGenerationResult = result
                    currentScreen = "edit_prompt"
                }
            )
            "edit_prompt" -> EditPromptScreen(
                generationResult = editingGenerationResult,
                onBack = { currentScreen = "gallery" }
            )
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataManagerScreen(uiState: UiState, viewModel: MainViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri: Uri? -> uri?.let { viewModel.loadDataFromFile(context, it) } }
    )
    val loadedFileNames by viewModel.loadedFileNames.collectAsState()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { TopAppBar(title = { Text("SETTINGS & DATA") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Text("Manage themes, slideshows, and custom data.", style = MaterialTheme.typography.bodyMedium, color = Color.Gray) }

            item {
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(
                        value = uiState.theme, onValueChange = {}, readOnly = true, label = { Text("Theme") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(), colors = textFieldColors()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        AppThemes.forEach { theme ->
                            DropdownMenuItem(text = { Text(theme.name) }, onClick = { viewModel.setTheme(theme.name); expanded = false })
                        }
                    }
                }
            }

            // Explicit types added to ConfigToggleRow lambda
            item { ConfigToggleRow("Show Slideshow", "Hide Slideshow", { mode: String -> (mode == "Show Slideshow") == uiState.showSlideshowOnSetup }, { mode: String -> viewModel.setShowSlideshowOnSetup(mode == "Show Slideshow") }) }

            item {
                val transitions = listOf("Crossfade", "Slide Horizontal", "Slide Vertical", "Zoom In", "Pop")
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(
                        value = uiState.slideshowTransition, onValueChange = {}, readOnly = true, label = { Text("Slideshow Transition") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(), colors = textFieldColors()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        transitions.forEach { transition ->
                            DropdownMenuItem(text = { Text(transition) }, onClick = { viewModel.setSlideshowTransition(transition); expanded = false })
                        }
                    }
                }
            }

            if (loadedFileNames.isNotEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Text("Loaded Files:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.CenterStart))
                    }
                }
                item {
                    LazyColumn(modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 150.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(8.dp)) {
                        items(loadedFileNames.values.toList()) { fileName ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(fileName, style = MaterialTheme.typography.bodySmall, color = Color.White)
                            }
                        }
                    }
                }
            }

            item { GradientButton("LOAD JSON FILE", Icons.Default.Add, onClick = { filePickerLauncher.launch("application/json") }) }
            item { OutlinedButton({ viewModel.clearApiKey(); Toast.makeText(context, "API Key cleared.", Toast.LENGTH_SHORT).show() }, modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) { Text("CLEAR API KEY", color = Color.Gray) } }
            item { OutlinedButton({ viewModel.resetToDefaultData(); Toast.makeText(context, "Data reset to defaults.", Toast.LENGTH_SHORT).show() }, modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)) { Text("RESET ALL DATA", color = MaterialTheme.colorScheme.error) } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(uiState: UiState, viewModel: MainViewModel, onStartGenerator: () -> Unit, onManageData: () -> Unit) {
    val gallery = viewModel.sessionGallery
    var showLightbox by remember { mutableStateOf(false) }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    if (showLightbox && selectedBitmap != null) {
        ImageLightbox(viewModel, GenerationResult("", bitmapToBase64(selectedBitmap!!)), { showLightbox = false }, { })
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { TopAppBar(title = { Text("PROMPT BUILDER") }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent), actions = { IconButton(onClick = onManageData) { Icon(Icons.Default.Settings, "Settings") } }) },
        bottomBar = { GradientButton("START GENERATOR", modifier = Modifier.padding(16.dp), onClick = onStartGenerator) }
    ) { padding ->
        Column(modifier = Modifier
            .padding(padding)
            .fillMaxSize()) {
            LazyColumn(modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(top = 16.dp)) {
                if (uiState.apiKey.isBlank()) { item { OutlinedTextField(uiState.apiKey, viewModel::setApiKey, label = { Text("Gemini API Key (Optional)") }, modifier = Modifier.fillMaxWidth(), colors = textFieldColors()) } }
                // Explicit types added to ConfigToggleRow lambdas
                item { ConfigToggleRow("SFW Mode", "NSFW Mode", { mode: String -> (mode == "NSFW Mode") == uiState.isNsfw }, { mode: String -> viewModel.setNsfw(mode == "NSFW Mode") }) }
                item { ConfigToggleRow("Manual", "Random", { it.lowercase() == uiState.generationMode }, { viewModel.setGenerationMode(it.lowercase()) }) }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ConfigSelectButton("Female", uiState.subjectMode == "Female", { viewModel.setSubjectMode("Female") }, Modifier.weight(1f))
                        ConfigSelectButton("Male", uiState.subjectMode == "Male", { viewModel.setSubjectMode("Male") }, Modifier.weight(1f))
                        ConfigSelectButton("Scenery", uiState.subjectMode == "Scenery", { viewModel.setSubjectMode("Scenery") }, Modifier.weight(1f))
                    }
                }
            }

            if (gallery.isNotEmpty() && uiState.showSlideshowOnSetup) {
                var currentImageIndex by remember { mutableStateOf(0) }
                LaunchedEffect(uiState.slideshowDuration) {
                    while (true) {
                        delay(uiState.slideshowDuration)
                        currentImageIndex = (currentImageIndex + 1) % gallery.size
                    }
                }
                val bitmap = gallery[currentImageIndex]

                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier
                    .padding(vertical = 16.dp)
                    .weight(1f)) {
                    AnimatedContent(
                        targetState = bitmap,
                        transitionSpec = {
                            when (uiState.slideshowTransition) {
                                "Slide Horizontal" -> (slideInHorizontally { w -> w } + fadeIn()).togetherWith(slideOutHorizontally { w -> -w } + fadeOut())
                                "Slide Vertical" -> (slideInVertically { h -> h } + fadeIn()).togetherWith(slideOutVertically { h -> -h } + fadeOut())
                                "Zoom In" -> (scaleIn(initialScale = 0.8f) + fadeIn()).togetherWith(scaleOut(targetScale = 1.2f) + fadeOut())
                                "Pop" -> (scaleIn(initialScale = 0.5f) + fadeIn()).togetherWith(scaleOut(targetScale = 0.5f) + fadeOut())
                                else -> fadeIn(animationSpec = tween(1000)).togetherWith(fadeOut(animationSpec = tween(1000)))
                            }
                        }, label = "Slideshow"
                    ) { targetBitmap: Bitmap -> // Explicit type added
                        Image(
                            bitmap = targetBitmap.asImageBitmap(), contentDescription = "Slideshow",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 40.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { selectedBitmap = targetBitmap; showLightbox = true },
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScreen(uiState: UiState, viewModel: MainViewModel, onBack: () -> Unit, onShowHistory: () -> Unit, onShowGallery: () -> Unit, onEditPrompt: (GenerationResult) -> Unit) {
    var showLightbox by remember { mutableStateOf(false) }
    val promptData by viewModel.promptData.collectAsState()

    if (showLightbox && uiState.currentBitmap != null) {
        val currentResult = GenerationResult(uiState.prompt, bitmapToBase64(uiState.currentBitmap!!))
        ImageLightbox(viewModel, currentResult, { showLightbox = false }) { onEditPrompt(currentResult); showLightbox = false }
    }

    fun combine(base: List<String>, nsfw: List<String>): List<String> = if (uiState.isNsfw) (base + listOf("-NSFW_SEPARATOR-") + nsfw) else base

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("PROMPT BUILDER") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } },
                actions = {
                    IconButton(onClick = onShowGallery) { Icon(Icons.Default.PhotoLibrary, "Gallery") }
                    IconButton(onClick = onShowHistory) { Icon(Icons.Default.History, "History") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        bottomBar = {
            Row(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background.copy(alpha = 0.9f)).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GradientButton("GENERATE PROMPT", modifier = Modifier.weight(1f), onClick = { viewModel.generatePromptString() })
                OutlinedButton({ viewModel.generateImage() }, modifier = Modifier.height(56.dp), enabled = !uiState.isLoading, border = BorderStroke(1.dp, if (uiState.apiKey.isBlank()) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary), colors = ButtonDefaults.outlinedButtonColors()) {
                    if (uiState.isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.primary) else Icon(Icons.Default.Image, "Visualize", tint = if (uiState.apiKey.isBlank()) Color.Gray else MaterialTheme.colorScheme.primary)
                }
            }
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (uiState.generationMode == "manual") {
                item { Accordion("Global Settings") { OptionalConfigDropdown("Aspect Ratio", promptData.aspectRatioList, viewModel, "aspectratio") } }
                if (uiState.subjectMode != "Scenery") {
                    item { Accordion("Identity") {
                        val subjects = if (uiState.subjectMode == "Female") combine(promptData.femaleSubjects, promptData.nsfwSubjects) else promptData.maleSubjects
                        ConfigDropdown("Subject", subjects, viewModel, "subject")
                        ConfigDropdown("Gender", if (uiState.subjectMode == "Female") promptData.femaleGenderList else promptData.maleGenderList, viewModel, "gender")
                    } }
                    item { Accordion("Appearance") {
                        ConfigDropdown("Hair Style", if (uiState.subjectMode == "Female") promptData.femaleHairStyleList else promptData.maleHairStyleList, viewModel, "hair")
                    } }
                } else {
                    item { Accordion("Scenery") {
                        ConfigDropdown("Background", promptData.backgrounds, viewModel, "bg")
                    } }
                }
                item { Accordion("Style") {
                    ConfigDropdown("Lighting", promptData.lightingList, viewModel, "light")
                    ConfigDropdown("Art Style", promptData.styleList, viewModel, "style")
                } }
            }
            item { OutlinedTextField(uiState.prompt, { viewModel.updatePromptText(it) }, modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp), label = { Text("Generated Prompt") }, colors = textFieldColors()) }
            item {
                val imageModifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                if (uiState.currentBitmap != null) Image(uiState.currentBitmap.asImageBitmap(), "Generated Image", modifier = imageModifier.clickable { showLightbox = true }, contentScale = ContentScale.Crop)
                else Box(modifier = imageModifier, contentAlignment = Alignment.Center) { Text("Image will appear here", color = Color.Gray) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(uiState: UiState, viewModel: MainViewModel, onBack: () -> Unit, onRestore: (String) -> Unit) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = { TopAppBar(title = { Text("PROMPT HISTORY") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } }, actions = { IconButton(onClick = { viewModel.clearHistory() }) { Icon(Icons.Default.DeleteForever, "Clear History", tint = MaterialTheme.colorScheme.error) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)) }
    ) { padding ->
        val history = uiState.history
        if (history.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text("No history yet.", color = Color.Gray) }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(history.asReversed()) { prompt ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = prompt, maxLines = 4, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { onRestore(prompt) }) { Text("RESTORE") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(viewModel: MainViewModel, onBack: () -> Unit, onEditPrompt: (GenerationResult) -> Unit) {
    val gallery = viewModel.sessionGallery
    Scaffold(containerColor = Color.Transparent, topBar = { TopAppBar(title = { Text("SESSION GALLERY") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)) }) { padding ->
        if (gallery.isEmpty()) Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text("No images generated.", color = Color.Gray) }
        else LazyVerticalGrid(columns = GridCells.Fixed(2), contentPadding = PaddingValues(8.dp), modifier = Modifier.padding(padding)) {
            items(gallery) { bitmap ->
                Image(bitmap = bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.aspectRatio(1f).padding(4.dp).clip(RoundedCornerShape(8.dp)).clickable { onEditPrompt(GenerationResult("", bitmapToBase64(bitmap))) }, contentScale = ContentScale.Crop)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPromptScreen(generationResult: GenerationResult?, onBack: () -> Unit) {
    Scaffold(containerColor = Color.Transparent, topBar = { TopAppBar(title = { Text("IMAGE DETAILS") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)) }) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            generationResult?.let {
                val bitmap = remember(it.base64ImageData) { base64ToBitmap(it.base64ImageData) }
                if (bitmap != null) Image(bitmap.asImageBitmap(), null, modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Fit)
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(value = it.prompt, onValueChange = {}, readOnly = true, label = { Text("Prompt Used") }, modifier = Modifier.fillMaxWidth(), colors = textFieldColors())
            }
        }
    }
}

@Composable
fun GradientButton(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = modifier.height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent), contentPadding = PaddingValues()) {
        Box(modifier = Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)), RoundedCornerShape(25.dp)), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) { Icon(icon, null, tint = Color.White); Spacer(Modifier.width(8.dp)) }
                Text(text, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ConfigToggleRow(option1: String, option2: String, isOption2Selected: (String) -> Boolean, onOptionSelected: (String) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
        val selectedColor = MaterialTheme.colorScheme.primary
        val modifier1 = Modifier.weight(1f).fillMaxHeight().background(if (!isOption2Selected(option2)) selectedColor else Color.Transparent).clickable { onOptionSelected(option1) }
        val modifier2 = Modifier.weight(1f).fillMaxHeight().background(if (isOption2Selected(option2)) selectedColor else Color.Transparent).clickable { onOptionSelected(option2) }
        Box(modifier = modifier1, contentAlignment = Alignment.Center) { Text(option1, color = if (!isOption2Selected(option2)) Color.White else Color.Gray) }
        Box(modifier = modifier2, contentAlignment = Alignment.Center) { Text(option2, color = if (isOption2Selected(option2)) Color.White else Color.Gray) }
    }
}

@Composable
fun ConfigSelectButton(text: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(onClick = onClick, modifier = modifier, colors = ButtonDefaults.outlinedButtonColors(containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent), border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)) {
        Text(text, color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray)
    }
}

@Composable
fun Accordion(title: String, content: @Composable ColumnScope.() -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), RoundedCornerShape(8.dp)).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))) {
        Row(modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Text(title, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold); Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null) }
        AnimatedVisibility(visible = expanded) { Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), content = content) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigDropdown(label: String, options: List<String>, viewModel: MainViewModel, key: String) {
    var expanded by remember { mutableStateOf(false) }
    var selectedText by remember { mutableStateOf(viewModel.selections[key] ?: "") }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(value = selectedText, onValueChange = {}, readOnly = true, label = { Text(label) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth(), colors = textFieldColors())
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { selection -> DropdownMenuItem(text = { Text(selection) }, onClick = { selectedText = selection; viewModel.updateSelection(key, selection); expanded = false }) }
        }
    }
}

@Composable
fun OptionalConfigDropdown(label: String, options: List<String>, viewModel: MainViewModel, key: String) { ConfigDropdown(label, options, viewModel, key) }

@Composable
fun ImageLightbox(viewModel: MainViewModel, result: GenerationResult, onDismiss: () -> Unit, onEdit: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            val bitmap = remember { base64ToBitmap(result.base64ImageData) }
            if (bitmap != null) Image(bitmap.asImageBitmap(), null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            Row(modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)) {
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, "Edit", tint = Color.White) }
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Close", tint = Color.White) }
            }
        }
    }
}

fun bitmapToBase64(bitmap: Bitmap): String {
    val byteArrayOutputStream = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, byteArrayOutputStream)
    return Base64.encodeToString(byteArrayOutputStream.toByteArray(), Base64.DEFAULT)
}

fun base64ToBitmap(base64String: String): Bitmap? {
    return try {
        val decodedBytes = Base64.decode(base64String, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
    } catch (e: Exception) { null }
}