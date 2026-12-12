package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.LutEntity
import com.example.ui.LmcCameraViewModel
import com.example.ui.components.BeforeAfterComparisonView
import com.example.ui.components.ProSliderRow
import com.example.ui.components.ProcessingHudCard
import com.example.ui.components.StudioScaffold
import com.example.ui.components.TelemetryBadge
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.GoldHdr
import com.example.ui.theme.OpticalGreen
import com.example.ui.theme.PixelBlue
import com.example.ui.theme.RecordRed
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SubtleOutline
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun LutStudioScreen(
    viewModel: LmcCameraViewModel,
    onBack: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenLibrary: () -> Unit
) {
    val allLuts by viewModel.allLuts.collectAsStateWithLifecycle()
    val activeLut by viewModel.activeLut.collectAsStateWithLifecycle()
    val intensity by viewModel.activeLutIntensity.collectAsStateWithLifecycle()
    val studioState by viewModel.studioState.collectAsStateWithLifecycle()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.loadStudioPhoto(uri)
    }

    StudioScaffold(
        title = "LUT Studio",
        subtitle = "3D .CUBE Color Engine • Original Preserved",
        onBack = onBack,
        actions = {
            IconButton(
                onClick = onOpenImport,
                modifier = Modifier.testTag("lut_studio_import_action")
            ) {
                Icon(Icons.Default.FileUpload, contentDescription = stringResource(R.string.cd_import_cube), tint = PixelBlue)
            }
        }
    ) { modifier ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BeforeAfterComparisonView(
                beforeBitmap = studioState.beforePreview,
                afterBitmap = studioState.afterPreview,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        tint = PixelBlue,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Pick a photo to preview 3D LUTs", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PixelBlue, contentColor = AmoledBlack),
                        modifier = Modifier.testTag("lut_studio_pick_photo_button")
                    ) {
                        Text("Select Photo")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    border = BorderStroke(1.dp, SubtleOutline),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lut_studio_change_photo")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Choose Photo", color = TextPrimary)
                }
                OutlinedButton(
                    onClick = onOpenLibrary,
                    border = BorderStroke(1.dp, PixelBlue),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lut_studio_open_library")
                ) {
                    Icon(Icons.Default.ColorLens, contentDescription = null, tint = PixelBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("LUT Library", color = PixelBlue)
                }
            }

            // LUT Selector Strip
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, SubtleOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("3D LUT Preset", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(
                            text = activeLut?.name ?: "None (Bypass)",
                            style = MaterialTheme.typography.labelMedium,
                            color = PixelBlue
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = activeLut == null,
                                onClick = { viewModel.selectLut(null) },
                                label = { Text("Original") },
                                modifier = Modifier.testTag("studio_lut_none")
                            )
                        }
                        items(allLuts, key = { it.id }) { lut ->
                            val selected = activeLut?.id == lut.id
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectLut(lut) },
                                label = { Text(lut.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PixelBlue.copy(alpha = 0.22f),
                                    selectedLabelColor = PixelBlue
                                ),
                                modifier = Modifier.testTag("studio_lut_${lut.id}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    ProSliderRow(
                        label = "LUT Intensity",
                        value = intensity,
                        valueRange = 0f..1f,
                        displayValue = "${(intensity * 100).roundToInt()}%",
                        onValueChange = { viewModel.setLutIntensity(it) },
                        testTag = "lut_intensity_slider"
                    )
                }
            }

            if (studioState.isProcessing && studioState.progress != null) {
                ProcessingHudCard(
                    progress = studioState.progress!!,
                    onCancel = { viewModel.cancelStudioProcessing() }
                )
            }

            studioState.statusMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = OpticalGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, OpticalGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = OpticalGreen,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = { viewModel.exportStudioPhoto(applyLut = true) },
                enabled = studioState.selectedPhotoUri != null && !studioState.isProcessing,
                colors = ButtonDefaults.buttonColors(containerColor = PixelBlue, contentColor = AmoledBlack),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("lut_studio_export_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Graded Copy to Gallery (Preserve Original)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun LutImportScreen(
    viewModel: LmcCameraViewModel,
    onBack: () -> Unit,
    onImportComplete: () -> Unit
) {
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var customName by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Imported") }
    var defaultIntensity by remember { mutableFloatStateOf(0.85f) }
    var newCategoryText by remember { mutableStateOf("") }
    var showNewCatDialog by remember { mutableStateOf(false) }
    var importResultMessage by remember { mutableStateOf<String?>(null) }
    var isImporting by remember { mutableStateOf(false) }

    val cubePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            importResultMessage = null
        }
    }

    if (showNewCatDialog) {
        AlertDialog(
            onDismissRequest = { showNewCatDialog = false },
            containerColor = SlateCard,
            title = { Text("Create LUT Category", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newCategoryText,
                    onValueChange = { newCategoryText = it },
                    label = { Text("Category Name") },
                    singleLine = true,
                    modifier = Modifier.testTag("new_category_input")
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = newCategoryText.trim()
                    if (clean.isNotEmpty()) {
                        viewModel.createLutCategory(clean)
                        selectedCategory = clean
                        newCategoryText = ""
                    }
                    showNewCatDialog = false
                }) {
                    Text("Create", color = PixelBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewCatDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    StudioScaffold(
        title = "Import LUT / LMC XML",
        subtitle = "3D .CUBE & LMC 8.4 .XML Universal Parser",
        onBack = onBack
    ) { modifier ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, PixelBlue.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.FileUpload,
                        contentDescription = null,
                        tint = PixelBlue,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (pickedUri == null) "Select a .CUBE LUT or LMC .XML Config" else "Selected: ${pickedUri?.lastPathSegment ?: "LUT / XML File"}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Supports 17³, 33³, 64³ 3D .cube files, 1D LUTs, and LMC 8.4 .xml configs calibrated to run smoothly on every Android device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { cubePickerLauncher.launch(arrayOf("*/*")) },
                        colors = ButtonDefaults.buttonColors(containerColor = PixelBlue, contentColor = AmoledBlack),
                        modifier = Modifier.testTag("pick_cube_file_button")
                    ) {
                        Text("Browse Storage (.CUBE / .XML)")
                    }
                }
            }

            OutlinedTextField(
                value = customName,
                onValueChange = { customName = it },
                label = { Text("LUT Display Name (Optional)") },
                placeholder = { Text("e.g., Golden Hour Cinema") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("import_lut_name_input")
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, SubtleOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Category", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        TextButton(
                            onClick = { showNewCatDialog = true },
                            modifier = Modifier.testTag("import_new_category_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New Category")
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories, key = { it.name }) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat.name,
                                onClick = { selectedCategory = cat.name },
                                label = { Text(cat.name) },
                                modifier = Modifier.testTag("import_cat_${cat.name}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    ProSliderRow(
                        label = "Default Intensity",
                        value = defaultIntensity,
                        valueRange = 0f..1f,
                        displayValue = "${(defaultIntensity * 100).roundToInt()}%",
                        onValueChange = { defaultIntensity = it },
                        testTag = "import_default_intensity_slider"
                    )
                }
            }

            importResultMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (msg.startsWith("Error")) RecordRed else OpticalGreen
                )
            }

            Button(
                onClick = {
                    val uri = pickedUri ?: return@Button
                    isImporting = true
                    scope.launch {
                        val res = viewModel.importCubeLut(
                            uri = uri,
                            name = customName.takeIf { it.isNotBlank() },
                            category = selectedCategory,
                            intensity = defaultIntensity
                        )
                        isImporting = false
                        res.fold(
                            onSuccess = { lut ->
                                importResultMessage = "Imported '${lut.name}' (${lut.gridSize}³) and activated in Camera!"
                                onImportComplete()
                            },
                            onFailure = { err ->
                                importResultMessage = "Error: ${err.localizedMessage ?: "Invalid .CUBE file"}"
                            }
                        )
                    }
                },
                enabled = pickedUri != null && !isImporting,
                colors = ButtonDefaults.buttonColors(containerColor = PixelBlue, contentColor = AmoledBlack),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_import_lut_button")
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isImporting) "Validating 3D Grid..." else "Import & Activate LUT", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun LutLibraryScreen(
    viewModel: LmcCameraViewModel,
    onBack: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenLutStudio: () -> Unit,
    onShootWithLut: () -> Unit
) {
    val allLuts by viewModel.allLuts.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val activeLut by viewModel.activeLut.collectAsStateWithLifecycle()

    var selectedFilter by remember { mutableStateOf("All") }
    var showNewCatDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }

    if (showNewCatDialog) {
        AlertDialog(
            onDismissRequest = { showNewCatDialog = false },
            containerColor = SlateCard,
            title = { Text("New LUT Category", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    label = { Text("Category Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newCategoryName.isNotBlank()) {
                        viewModel.createLutCategory(newCategoryName)
                        selectedFilter = newCategoryName.trim()
                        newCategoryName = ""
                    }
                    showNewCatDialog = false
                }) {
                    Text("Save", color = PixelBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewCatDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    val filteredLuts = remember(allLuts, selectedFilter) {
        when (selectedFilter) {
            "All" -> allLuts
            "Favorites" -> allLuts.filter { it.isFavorite }
            else -> allLuts.filter { it.category == selectedFilter }
        }
    }

    StudioScaffold(
        title = "LUT Library",
        subtitle = "${allLuts.size} 3D LUTs • Custom Categories & Favorites",
        onBack = onBack,
        actions = {
            IconButton(
                onClick = { showNewCatDialog = true },
                modifier = Modifier.testTag("library_add_category_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create custom LUT category", tint = TextPrimary)
            }
            IconButton(
                onClick = onOpenImport,
                modifier = Modifier.testTag("library_import_button")
            ) {
                Icon(Icons.Default.FileUpload, contentDescription = stringResource(R.string.cd_import_cube), tint = PixelBlue)
            }
        }
    ) { modifier ->
        Column(modifier = modifier.fillMaxSize()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedFilter == "All",
                        onClick = { selectedFilter = "All" },
                        label = { Text("All (${allLuts.size})") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedFilter == "Favorites",
                        onClick = { selectedFilter = "Favorites" },
                        label = { Text("Favorites") },
                        leadingIcon = {
                            Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldHdr)
                        }
                    )
                }
                items(categories, key = { it.name }) { cat ->
                    FilterChip(
                        selected = selectedFilter == cat.name,
                        onClick = { selectedFilter = cat.name },
                        label = { Text(cat.name) }
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredLuts, key = { it.id }) { lut ->
                    val isActive = activeLut?.id == lut.id
                    LutLibraryCard(
                        lut = lut,
                        isActive = isActive,
                        onActivate = {
                            viewModel.selectLut(lut)
                            onShootWithLut()
                        },
                        onPreviewInStudio = {
                            viewModel.selectLut(lut)
                            onOpenLutStudio()
                        },
                        onToggleFavorite = { viewModel.toggleFavoriteLut(lut) },
                        onDelete = { viewModel.deleteCustomLut(lut) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LutLibraryCard(
    lut: LutEntity,
    isActive: Boolean,
    onActivate: () -> Unit,
    onPreviewInStudio: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = Color(lut.accentHex)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SlateCard,
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, if (isActive) PixelBlue else SubtleOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onActivate() }
            .testTag("lut_library_card_${lut.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(text = lut.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "${lut.category} • ${lut.gridSize}³ 3D LUT",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isActive) {
                        TelemetryBadge(
                            text = "ACTIVE",
                            color = PixelBlue,
                            containerColor = PixelBlue.copy(alpha = 0.16f)
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("favorite_lut_${lut.id}")
                    ) {
                        Icon(
                            imageVector = if (lut.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = stringResource(R.string.cd_favorite_lut),
                            tint = if (lut.isFavorite) GoldHdr else TextSecondary
                        )
                    }
                    if (!lut.isBuiltIn) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("delete_lut_${lut.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete custom LUT",
                                tint = RecordRed
                            )
                        }
                    }
                }
            }
            if (lut.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = lut.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onActivate,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isActive) OpticalGreen else PixelBlue,
                        contentColor = AmoledBlack
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isActive) "Shoot Now (Active)" else "Select & Shoot")
                }
                OutlinedButton(
                    onClick = onPreviewInStudio,
                    border = BorderStroke(1.dp, SubtleOutline),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Preview Photo", color = TextPrimary)
                }
            }
        }
    }
}
