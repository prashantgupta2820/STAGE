package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.audio.AudioPlaybackState
import com.example.data.ArtistProfile
import com.example.data.MediaType
import com.example.data.PortfolioPost
import com.example.data.StageDisciplines
import com.example.ui.components.ArtistAvatar
import com.example.ui.components.MusicTrackPlayerCard
import com.example.ui.components.StageArtworkImage
import com.example.ui.components.StageEmptyState
import com.example.ui.theme.StageChampagneGold
import com.example.ui.utils.ImageCodec
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistProfileScreen(
    artist: ArtistProfile?,
    artistPosts: List<PortfolioPost>,
    isOwnProfile: Boolean,
    isFollowing: Boolean,
    isSubmitting: Boolean,
    audioState: AudioPlaybackState,
    onBack: (() -> Unit)? = null,
    onToggleFollow: (String) -> Unit,
    onMessageArtist: (ArtistProfile) -> Unit,
    onOrderCommission: (
        artist: ArtistProfile,
        title: String,
        brief: String,
        discipline: String,
        budgetUsd: Long,
        deadline: String,
        onDone: () -> Unit
    ) -> Unit,
    onSaveProfile: (
        handle: String,
        displayName: String,
        university: String,
        discipline: String,
        bio: String,
        avatarKey: String,
        openForCommissions: Boolean,
        startingPriceUsd: Long,
        commissionSummary: String,
        onDone: () -> Unit
    ) -> Unit,
    onToggleAudio: (String, String) -> Unit,
    onSeekAudio: (String, Float) -> Unit,
    onOpenAiStudio: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isOwnProfile && onBack != null) {
        BackHandler(onBack = onBack)
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0=All, 1=Artwork, 2=Music
    var showEditSheet by remember { mutableStateOf(false) }
    var showCommissionSheet by remember { mutableStateOf(false) }
    var inspectedPost by remember { mutableStateOf<PortfolioPost?>(null) }

    if (artist == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val displayedPosts = remember(artistPosts, selectedTab) {
        when (selectedTab) {
            1 -> artistPosts.filter { it.resolvedMediaType == MediaType.ARTWORK }
            2 -> artistPosts.filter { it.resolvedMediaType == MediaType.MUSIC }
            else -> artistPosts
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Profile Header Bar
        Row(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isOwnProfile && onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "@${artist.handle}",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isOwnProfile) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onOpenAiStudio,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Stage AI Studio",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sign out"
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            // Instagram-style Bio & Metrics Header
            item(key = "profile_info") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        ArtistAvatar(
                            avatarKey = artist.avatarKey,
                            displayName = artist.displayName,
                            size = 82.dp,
                            highlightRing = artist.openForCommissions
                        )
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ProfileStatColumn(value = artistPosts.size.toString(), label = "Works")
                            ProfileStatColumn(value = artist.followersCount.toString(), label = "Followers")
                            ProfileStatColumn(value = artist.followingCount.toString(), label = "Following")
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = artist.displayName,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${artist.discipline} • ${artist.university}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (artist.bio.isNotBlank()) {
                            Text(
                                text = artist.bio,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    // Commission Pricing Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (artist.openForCommissions) StageChampagneGold.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Handshake,
                                contentDescription = null,
                                tint = if (artist.openForCommissions) StageChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (artist.openForCommissions) {
                                        "Commissions Open • Starting at $${artist.startingPriceUsd}"
                                    } else {
                                        "Commissions Currently Paused"
                                    },
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (artist.commissionSummary.isNotBlank()) {
                                    Text(
                                        text = artist.commissionSummary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Action Buttons Row
                    if (isOwnProfile) {
                        OutlinedButton(
                            onClick = { showEditSheet = true },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("edit_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Edit Portfolio & Commission Rates")
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onToggleFollow(artist.userId) },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("follow_artist_button")
                            ) {
                                Text(if (isFollowing) "Following" else "Follow")
                            }
                            OutlinedButton(
                                onClick = { onMessageArtist(artist) },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("message_artist_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MailOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Message")
                            }
                        }
                        if (artist.openForCommissions) {
                            Button(
                                onClick = { showCommissionSheet = true },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("order_commission_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Handshake,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Order Commission (From $${artist.startingPriceUsd})")
                            }
                        }
                    }
                }
            }

            // Portfolio Tabs
            item(key = "portfolio_tabs") {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("All") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Artwork") })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Music") })
                }
            }

            if (displayedPosts.isEmpty()) {
                item(key = "empty_portfolio") {
                    StageEmptyState(
                        icon = Icons.Outlined.Brush,
                        title = "No works yet",
                        subtitle = if (isOwnProfile) {
                            "Publish artwork or music tracks from the Create tab to build your portfolio."
                        } else {
                            "This creator hasn't posted works in this category yet."
                        }
                    )
                }
            } else {
                val rows = displayedPosts.chunked(3)
                items(rows.size) { idx ->
                    val rowItems = rows[idx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        rowItems.forEach { post ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clickable { inspectedPost = post }
                            ) {
                                StageArtworkImage(
                                    artworkKey = post.artworkKey,
                                    contentDescription = post.title,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (post.resolvedMediaType == MediaType.MUSIC) {
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.GraphicEq,
                                            contentDescription = "Music track",
                                            tint = Color.White,
                                            modifier = Modifier
                                                .padding(4.dp)
                                                .size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    // Inspected Post Lightbox Dialog
    inspectedPost?.let { post ->
        Dialog(onDismissRequest = { inspectedPost = null }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (post.resolvedMediaType == MediaType.MUSIC) {
                        MusicTrackPlayerCard(
                            postId = post.id,
                            title = post.title,
                            artistName = post.authorName,
                            artworkKey = post.artworkKey,
                            durationSec = post.audioDurationSec,
                            playbackState = audioState,
                            onTogglePlay = {
                                onToggleAudio(post.id, post.audioTrackKey.ifBlank { "campus_nocturne" })
                            },
                            onSeekFraction = { onSeekAudio(post.id, it) },
                            onDoubleTap = {},
                            showHeartOverlay = false,
                            modifier = Modifier.clip(RoundedCornerShape(16.dp))
                        )
                    } else {
                        StageArtworkImage(
                            artworkKey = post.artworkKey,
                            contentDescription = post.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                    Text(text = post.title, style = MaterialTheme.typography.titleLarge)
                    if (post.caption.isNotBlank()) {
                        Text(text = post.caption, style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${post.likesCount} likes • ${post.commentsCount} comments",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { inspectedPost = null },
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }

    // Edit Profile & Commission Rates Bottom Sheet
    if (showEditSheet) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val standardCategories = remember { setOf("Artist", "Music", "Dancer") }
        var handle by remember(artist) { mutableStateOf(artist.handle) }
        var displayName by remember(artist) { mutableStateOf(artist.displayName) }
        var university by remember(artist) { mutableStateOf(artist.university) }
        var selectedCategory by remember(artist) {
            mutableStateOf(
                if (artist.discipline in standardCategories) artist.discipline else "Other"
            )
        }
        var customCategory by remember(artist) {
            mutableStateOf(
                if (artist.discipline in standardCategories || artist.discipline == "Other") "" else artist.discipline
            )
        }
        var bio by remember(artist) { mutableStateOf(artist.bio) }
        var avatarKey by remember(artist) { mutableStateOf(artist.avatarKey) }
        var openComm by remember(artist) { mutableStateOf(artist.openForCommissions) }
        var priceText by remember(artist) { mutableStateOf(artist.startingPriceUsd.toString()) }
        var commSummary by remember(artist) { mutableStateOf(artist.commissionSummary) }

        val avatarPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    ImageCodec.uriToCompactDataUri(context, uri, maxSidePx = 420)?.let {
                        avatarKey = it
                    }
                }
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showEditSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Edit Studio Profile", style = MaterialTheme.typography.titleLarge)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ArtistAvatar(avatarKey = avatarKey, displayName = displayName, size = 60.dp)
                    OutlinedButton(
                        onClick = {
                            avatarPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Change Profile Photo")
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(com.example.ui.components.StudioArtPresets.all) { preset ->
                        FilterChip(
                            selected = avatarKey == preset.key,
                            onClick = { avatarKey = preset.key },
                            label = { Text(preset.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(60) },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it.take(30) },
                    label = { Text("Username") },
                    prefix = { Text("@") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = university,
                    onValueChange = { university = it.take(80) },
                    label = { Text("University / Studio") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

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

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(300) },
                    label = { Text("Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Accept Commission Work", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (openComm) "Visible for commission orders" else "Portfolio showcase only",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = openComm, onCheckedChange = { openComm = it })
                }
                if (openComm) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Starting Price (USD)") },
                        prefix = { Text("$") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = commSummary,
                        onValueChange = { commSummary = it.take(250) },
                        label = { Text("Commission Work Details") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    onClick = {
                        val resolvedDiscipline = if (selectedCategory == "Other") {
                            customCategory.trim().ifEmpty { "Other" }.take(50)
                        } else {
                            selectedCategory
                        }
                        onSaveProfile(
                            handle,
                            displayName,
                            university,
                            resolvedDiscipline,
                            bio,
                            avatarKey,
                            openComm,
                            if (openComm) (priceText.toLongOrNull() ?: 35L) else 0L,
                            commSummary
                        ) {
                            showEditSheet = false
                        }
                    },
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Text(if (isSubmitting) "Saving..." else "Save Profile")
                }
            }
        }
    }

    // Order Commission Bottom Sheet
    if (showCommissionSheet) {
        var title by remember { mutableStateOf("") }
        var brief by remember { mutableStateOf("") }
        var budgetText by remember(artist) {
            mutableStateOf(artist.startingPriceUsd.coerceAtLeast(15L).toString())
        }
        var deadline by remember { mutableStateOf("7 days") }

        ModalBottomSheet(
            onDismissRequest = { showCommissionSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Order Commission from ${artist.displayName}", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Starting rate: $${artist.startingPriceUsd} • ${artist.commissionSummary}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    label = { Text("Project Title") },
                    placeholder = { Text("e.g. Acoustic Intro Track / Charcoal Portrait") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("commission_title_input")
                )
                OutlinedTextField(
                    value = brief,
                    onValueChange = { brief = it.take(600) },
                    label = { Text("Creative Brief & Deliverables") },
                    placeholder = { Text("Describe dimensions, mood, instrumentation, or references...") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("commission_brief_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { budgetText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Budget (USD)") },
                        prefix = { Text("$") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = deadline,
                        onValueChange = { deadline = it.take(40) },
                        label = { Text("Timeline") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        val budget = (budgetText.toLongOrNull() ?: artist.startingPriceUsd).coerceIn(5L, 5000L)
                        onOrderCommission(artist, title, brief, artist.discipline, budget, deadline) {
                            showCommissionSheet = false
                        }
                    },
                    enabled = !isSubmitting && title.isNotBlank() && brief.isNotBlank(),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("submit_commission_button")
                ) {
                    Text(if (isSubmitting) "Sending Request..." else "Send Commission Request")
                }
            }
        }
    }
}

@Composable
private fun ProfileStatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
