package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.StageDisciplines
import com.example.ui.components.ArtistAvatar
import com.example.ui.components.StudioArtPresets
import com.example.ui.theme.StageChampagneGold
import com.example.ui.utils.ImageCodec
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

@Composable
fun ProfileOnboardingScreen(
    firebaseUser: FirebaseUser,
    isSubmitting: Boolean,
    errorMessage: String?,
    onCreateProfile: (
        handle: String,
        displayName: String,
        university: String,
        discipline: String,
        bio: String,
        avatarKey: String,
        openForCommissions: Boolean,
        startingPriceUsd: Long,
        commissionSummary: String
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val defaultName = remember(firebaseUser.uid) {
        firebaseUser.displayName?.trim()?.take(60).orEmpty().ifBlank { "Stage Creator" }
    }
    val defaultHandle = remember(firebaseUser.uid) {
        val rawPrefix = firebaseUser.email
            ?.substringBefore("@")
            ?.lowercase()
            ?.replace(Regex("[^a-z0-9_.]"), "")
            ?.take(24)
            .orEmpty()
        if (rawPrefix.length >= 2) rawPrefix else "stage_${firebaseUser.uid.take(5).lowercase()}"
    }

    var displayName by remember(firebaseUser.uid) { mutableStateOf(defaultName) }
    var handle by remember(firebaseUser.uid) { mutableStateOf(defaultHandle) }
    var university by remember(firebaseUser.uid) { mutableStateOf("Campus Studio") }
    var bio by remember(firebaseUser.uid) { mutableStateOf("") }
    var selectedCategory by remember(firebaseUser.uid) { mutableStateOf(StageDisciplines.ALL.first()) }
    var customCategory by remember(firebaseUser.uid) { mutableStateOf("") }
    var avatarKey by remember(firebaseUser.uid) { mutableStateOf("charcoal") }
    var openForCommissions by remember(firebaseUser.uid) { mutableStateOf(true) }
    var priceText by remember(firebaseUser.uid) { mutableStateOf("35") }
    var commissionSummary by remember(firebaseUser.uid) { mutableStateOf("") }
    var isProcessingPhoto by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingPhoto = true
                ImageCodec.uriToCompactDataUri(context, uri, maxSidePx = 420)?.let { compact ->
                    avatarKey = compact
                }
                isProcessingPhoto = false
            }
        }
    }

    val sanitizedHandle = remember(handle) {
        handle.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30)
    }
    val canSubmit = !isSubmitting &&
        !isProcessingPhoto &&
        displayName.trim().isNotEmpty() &&
        sanitizedHandle.length in 2..30 &&
        (!openForCommissions || priceText.toLongOrNull() != null)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "WELCOME TO STAGE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Create your studio profile",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Tell campus creators and commission clients who you are, your category, and your rates.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("onboarding_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign out"
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Profile Picture Picker
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Profile Picture",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            ArtistAvatar(
                                avatarKey = avatarKey,
                                displayName = displayName.ifBlank { "S" },
                                size = 76.dp,
                                highlightRing = openForCommissions
                            )
                            if (isProcessingPhoto) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    avatarPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("onboarding_pick_avatar_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoLibrary,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Upload Photo")
                            }
                            Text(
                                text = "Or pick a studio avatar below",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StudioArtPresets.all) { preset ->
                            val selected = avatarKey == preset.key
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .clickable { avatarKey = preset.key }
                                    .testTag("onboarding_avatar_preset_${preset.key}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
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

            // Identity & Description
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Creator Details",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(60) },
                    label = { Text("Name") },
                    placeholder = { Text("Your full name or stage name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_name_input")
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it.take(30) },
                    label = { Text("Username") },
                    prefix = { Text("@") },
                    supportingText = {
                        Text(
                            if (sanitizedHandle.length < 2) "Use 2–30 letters, numbers, or underscores"
                            else "Your Stage handle: @$sanitizedHandle"
                        )
                    },
                    isError = handle.isNotEmpty() && sanitizedHandle.length < 2,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_username_input")
                )
                OutlinedTextField(
                    value = university,
                    onValueChange = { university = it.take(80) },
                    label = { Text("University / Studio") },
                    placeholder = { Text("e.g. Fine Arts Dept, Music Conservatory") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_university_input")
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(300) },
                    label = { Text("Description") },
                    placeholder = { Text("Describe your art style, instruments, dance background, or creative focus...") },
                    minLines = 3,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_bio_input")
                )
            }

            // Category Selector: Artist, Music, Dancer, Other
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Choose what best represents your craft on Stage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val rows = StageDisciplines.ALL.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { category ->
                                CategoryOptionCard(
                                    label = category,
                                    icon = categoryIcon(category),
                                    selected = selectedCategory == category,
                                    onClick = {
                                        selectedCategory = category
                                        if (category == "Music" && avatarKey == "charcoal") {
                                            avatarKey = "vinyl"
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("onboarding_category_${category.lowercase()}")
                                )
                            }
                        }
                    }
                }
                AnimatedVisibility(visible = selectedCategory == "Other") {
                    OutlinedTextField(
                        value = customCategory,
                        onValueChange = { customCategory = it.take(50) },
                        label = { Text("Specify Category (Optional)") },
                        placeholder = { Text("e.g. Filmmaker, Sculptor, Photographer") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .testTag("onboarding_custom_category_input")
                    )
                }
            }

            // Commission Work Choice & Pricing
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (openForCommissions) StageChampagneGold.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Commission Work",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Choose whether students and clients can hire you for custom commissions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CommissionModeCard(
                            title = "Accept Commissions",
                            subtitle = "Set your price & take orders",
                            icon = Icons.Filled.Handshake,
                            selected = openForCommissions,
                            onClick = { openForCommissions = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_commission_open")
                        )
                        CommissionModeCard(
                            title = "Showcase Only",
                            subtitle = "Share portfolio without orders",
                            icon = Icons.Filled.Visibility,
                            selected = !openForCommissions,
                            onClick = { openForCommissions = false },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_commission_showcase")
                        )
                    }

                    AnimatedVisibility(visible = openForCommissions) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = priceText,
                                onValueChange = { priceText = it.filter { ch -> ch.isDigit() }.take(4) },
                                label = { Text("Starting Price (USD)") },
                                prefix = { Text("$") },
                                supportingText = { Text("Shown on your profile & commission card") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_price_input")
                            )
                            OutlinedTextField(
                                value = commissionSummary,
                                onValueChange = { commissionSummary = it.take(250) },
                                label = { Text("What commission work do you offer?") },
                                placeholder = {
                                    Text(
                                        when (selectedCategory) {
                                            "Music" -> "e.g. Custom beats, mixing, acoustic guitar stems..."
                                            "Dancer" -> "e.g. Choreography for events, music videos, workshops..."
                                            "Other" -> "e.g. Event photography, short films, 3D renders..."
                                            else -> "e.g. Charcoal portraits, album covers, campus murals..."
                                        }
                                    )
                                },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_commission_summary_input")
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val finalDiscipline = if (selectedCategory == "Other") {
                        customCategory.trim().ifEmpty { "Other" }.take(50)
                    } else {
                        selectedCategory
                    }
                    val startingPrice = if (openForCommissions) {
                        (priceText.toLongOrNull() ?: 35L).coerceIn(0L, 5000L)
                    } else {
                        0L
                    }
                    onCreateProfile(
                        sanitizedHandle,
                        displayName.trim(),
                        university.trim().ifEmpty { "Campus Studio" },
                        finalDiscipline,
                        bio.trim(),
                        avatarKey,
                        openForCommissions,
                        startingPrice,
                        commissionSummary.trim()
                    )
                },
                enabled = canSubmit,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(vertical = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("create_profile_submit_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Creating Studio Profile...")
                } else {
                    Text(
                        text = "Create Profile & Enter Stage",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun categoryIcon(category: String): ImageVector = when (category) {
    "Music" -> Icons.Filled.MusicNote
    "Dancer" -> Icons.Filled.DirectionsRun
    "Other" -> Icons.Filled.AutoAwesome
    else -> Icons.Filled.Brush
}

@Composable
private fun CategoryOptionCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CommissionModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
