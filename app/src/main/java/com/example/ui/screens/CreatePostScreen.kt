package com.example.ui.screens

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.audio.BundledAudioCatalog
import com.example.data.MediaType
import com.example.data.StageDisciplines
import com.example.ui.components.StageArtworkImage
import com.example.ui.components.StudioArtPresets
import com.example.ui.utils.ImageCodec
import kotlinx.coroutines.launch

@Composable
fun CreatePostScreen(
    isSubmitting: Boolean,
    defaultDiscipline: String,
    onPublish: (
        mediaType: MediaType,
        title: String,
        caption: String,
        discipline: String,
        artworkKey: String,
        audioTrackKey: String,
        audioDurationSec: Long,
        commissionOpen: Boolean,
        commissionPriceUsd: Long
    ) -> Unit,
    onOpenAiStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val standardCategories = remember { setOf("Artist", "Music", "Dancer") }
    var mediaType by remember { mutableStateOf(MediaType.ARTWORK) }
    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var selectedCategory by remember(defaultDiscipline) {
        mutableStateOf(
            when {
                defaultDiscipline in standardCategories -> defaultDiscipline
                defaultDiscipline.isNotBlank() -> "Other"
                else -> StageDisciplines.ALL.first()
            }
        )
    }
    var customCategory by remember(defaultDiscipline) {
        mutableStateOf(
            if (defaultDiscipline in standardCategories || defaultDiscipline == "Other" || defaultDiscipline.isBlank()) {
                ""
            } else {
                defaultDiscipline
            }
        )
    }
    var artworkKey by remember { mutableStateOf("charcoal") }
    var selectedAudioStem by remember { mutableStateOf(BundledAudioCatalog.stems.first()) }
    var commissionOpen by remember { mutableStateOf(true) }
    var commissionPriceText by remember { mutableStateOf("45") }
    var isProcessingPhoto by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingPhoto = true
                val compact = ImageCodec.uriToCompactDataUri(context, uri)
                if (compact != null) {
                    artworkKey = compact
                }
                isProcessingPhoto = false
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Publish to Stage",
                    style = MaterialTheme.typography.headlineMedium
                )
                OutlinedButton(
                    onClick = onOpenAiStudio,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("AI Critique", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Artwork vs Music Segmented Selector
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                MediaType.entries.forEachIndexed { index, type ->
                    SegmentedButton(
                        selected = mediaType == type,
                        onClick = {
                            mediaType = type
                            if (type == MediaType.MUSIC) {
                                selectedCategory = "Music"
                                if (artworkKey == "charcoal") artworkKey = "vinyl"
                            } else if (selectedCategory == "Music") {
                                selectedCategory = "Artist"
                                if (artworkKey == "vinyl") artworkKey = "charcoal"
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = MediaType.entries.size),
                        icon = {
                            Icon(
                                imageVector = if (type == MediaType.ARTWORK) Icons.Filled.Brush else Icons.Filled.MusicNote,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.testTag("media_type_${type.name.lowercase()}")
                    ) {
                        Text(type.label)
                    }
                }
            }

            // Visual Artwork / Album Cover Preview + Photo Picker
            Surface(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        StageArtworkImage(
                            artworkKey = artworkKey,
                            contentDescription = "Selected artwork preview",
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isProcessingPhoto) {
                            CircularProgressIndicator()
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (mediaType == MediaType.MUSIC) "Cover Art" else "Artwork Image",
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("pick_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Choose Photo")
                        }
                    }

                    Text(
                        text = "Or pick a Campus Studio sample:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(StudioArtPresets.all) { preset ->
                            val selected = artworkKey == preset.key
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .clickable { artworkKey = preset.key }
                                    .testTag("preset_${preset.key}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Audio Stem Selector when publishing Music
            if (mediaType == MediaType.MUSIC) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Select Campus Audio Stem",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        BundledAudioCatalog.stems.forEach { stem ->
                            val selected = selectedAudioStem.key == stem.key
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedAudioStem = stem }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stem.label,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "0:${"%02d".format(stem.durationSec)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(100) },
                label = { Text(if (mediaType == MediaType.MUSIC) "Track Title" else "Artwork Title") },
                placeholder = { Text(if (mediaType == MediaType.MUSIC) "e.g. Late Night Quad Demo" else "e.g. Graphite Figure Study IV") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_title_input")
            )

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(500) },
                label = { Text("Story, medium & process notes") },
                placeholder = { Text("Share materials, instruments, or inspiration...") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_caption_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Category", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StageDisciplines.ALL) { item ->
                        FilterChip(
                            selected = selectedCategory == item,
                            onClick = { selectedCategory = item },
                            label = { Text(item) }
                        )
                    }
                }
                if (selectedCategory == "Other") {
                    OutlinedTextField(
                        value = customCategory,
                        onValueChange = { customCategory = it.take(50) },
                        label = { Text("Specify Category (Optional)") },
                        placeholder = { Text("e.g. Filmmaker, Sculptor, Photographer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Available for Commissions", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Allow campus clients to request similar work.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = commissionOpen,
                            onCheckedChange = { commissionOpen = it }
                        )
                    }

                    if (commissionOpen) {
                        OutlinedTextField(
                            value = commissionPriceText,
                            onValueChange = { input ->
                                commissionPriceText = input.filter { it.isDigit() }.take(4)
                            },
                            label = { Text("Starting Price (USD)") },
                            prefix = { Text("$") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val price = commissionPriceText.toLongOrNull() ?: 0L
                    val finalDiscipline = if (selectedCategory == "Other") {
                        customCategory.trim().ifEmpty { "Other" }.take(50)
                    } else {
                        selectedCategory
                    }
                    onPublish(
                        mediaType,
                        title,
                        caption,
                        finalDiscipline,
                        artworkKey,
                        if (mediaType == MediaType.MUSIC) selectedAudioStem.key else "",
                        if (mediaType == MediaType.MUSIC) selectedAudioStem.durationSec else 0L,
                        commissionOpen,
                        price
                    )
                },
                enabled = !isSubmitting && !isProcessingPhoto && title.isNotBlank(),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("publish_post_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Publishing...")
                } else {
                    Text("Publish to Campus Feed", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
