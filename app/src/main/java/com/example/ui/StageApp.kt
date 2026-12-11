package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.ai.StageAiViewModel
import com.example.audio.StageAudioPlayer
import com.example.core.attemptAutoSignIn
import com.example.core.authStateFlow
import com.example.core.signOut
import com.example.data.MediaType
import com.example.data.PortfolioPost
import com.example.data.StageRepository
import com.example.data.UiState
import com.example.ui.components.MusicTrackPlayerCard
import com.example.ui.components.StageArtworkImage
import com.example.ui.components.StageEmptyState
import com.example.ui.screens.ArtistProfileScreen
import com.example.ui.screens.CreatePostScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.MessagesAndCommissionsScreen
import com.example.ui.screens.PreLoginLandingScreen
import com.example.ui.screens.ProfileOnboardingScreen
import com.example.ui.screens.StageAiSheet
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class StageTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    FEED("Feed", Icons.Filled.Home, Icons.Outlined.Home),
    EXPLORE("Explore", Icons.Filled.Explore, Icons.Outlined.Explore),
    CREATE("Create", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
    INBOX("Inbox", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun StageApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val firebaseReady = remember(context) {
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            true
        } else {
            runCatching { FirebaseApp.initializeApp(context) != null }.getOrDefault(false)
        }
    }

    if (!firebaseReady) {
        PreLoginLandingScreen(onAuthSuccess = {})
        return
    }

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        PreLoginLandingScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedStageApp(
                firebaseUser = user,
                onSignOut = {
                    signOut(credentialManager, scope)
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedStageApp(
    firebaseUser: FirebaseUser,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val uid = firebaseUser.uid

    val stageViewModel: StageViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StageViewModel(StageRepository(db), uid)
            }
        }
    )

    val aiViewModel: StageAiViewModel = viewModel(
        key = "ai_$uid",
        factory = viewModelFactory {
            initializer { StageAiViewModel() }
        }
    )

    val audioPlayer = remember(context.applicationContext) {
        StageAudioPlayer(context.applicationContext)
    }
    DisposableEffect(audioPlayer) {
        onDispose { audioPlayer.release() }
    }

    val artistsState by stageViewModel.artistsState.collectAsStateWithLifecycle()
    val myArtistState by stageViewModel.myArtistState.collectAsStateWithLifecycle()
    val postsState by stageViewModel.postsState.collectAsStateWithLifecycle()
    val followingIds by stageViewModel.followingIds.collectAsStateWithLifecycle()
    val likedPostIds by stageViewModel.likedPostIds.collectAsStateWithLifecycle()
    val commentsState by stageViewModel.activeCommentsState.collectAsStateWithLifecycle()
    val conversationsState by stageViewModel.conversationsState.collectAsStateWithLifecycle()
    val messagesState by stageViewModel.activeMessagesState.collectAsStateWithLifecycle()
    val commissionsState by stageViewModel.commissionsState.collectAsStateWithLifecycle()
    val bannerMessage by stageViewModel.bannerMessage.collectAsStateWithLifecycle()
    val isSubmitting by stageViewModel.isSubmitting.collectAsStateWithLifecycle()
    val audioState by audioPlayer.state.collectAsStateWithLifecycle()

    when (val profileState = myArtistState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                StageEmptyState(
                    icon = Icons.Outlined.WarningAmber,
                    title = "Couldn't load your studio profile",
                    subtitle = profileState.message,
                    actionLabel = "Sign Out",
                    onAction = onSignOut
                )
            }
            return
        }
        is UiState.Success -> {
            if (profileState.data == null) {
                ProfileOnboardingScreen(
                    firebaseUser = firebaseUser,
                    isSubmitting = isSubmitting,
                    errorMessage = bannerMessage,
                    onCreateProfile = { handle, name, uni, disc, bio, avatar, openComm, price, summary ->
                        stageViewModel.clearBanner()
                        stageViewModel.createProfile(
                            user = firebaseUser,
                            handle = handle,
                            displayName = name,
                            university = uni,
                            discipline = disc,
                            bio = bio,
                            avatarKey = avatar,
                            openForCommissions = openComm,
                            startingPriceUsd = price,
                            commissionSummary = summary
                        )
                    },
                    onSignOut = onSignOut
                )
                return
            }
        }
    }

    var currentTab by remember { mutableStateOf(StageTab.FEED) }
    var viewedArtistId by remember { mutableStateOf<String?>(null) }
    var activeConversationId by remember { mutableStateOf<String?>(null) }
    var showAiSheet by remember { mutableStateOf(false) }
    var inspectedPost by remember { mutableStateOf<PortfolioPost?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            stageViewModel.clearBanner()
        }
    }

    if (currentTab != StageTab.FEED && viewedArtistId == null && activeConversationId == null) {
        BackHandler { currentTab = StageTab.FEED }
    }

    val myArtist = (myArtistState as? UiState.Success)?.data
    val allArtists = (artistsState as? UiState.Success)?.data.orEmpty()
    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && viewedArtistId == null && activeConversationId == null) {
                    NavigationBar {
                        StageTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    viewedArtistId = null
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .navigationBarsPadding()
                    ) {
                        StageTab.entries.forEach { tab ->
                            val selected = currentTab == tab && viewedArtistId == null
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    viewedArtistId = null
                                    activeConversationId = null
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val targetArtistId = viewedArtistId
                    if (targetArtistId != null) {
                        val targetArtist = allArtists.firstOrNull { it.userId == targetArtistId }
                        val targetPosts = remember(allPosts, targetArtistId) {
                            allPosts.filter { it.authorId == targetArtistId }
                        }
                        ArtistProfileScreen(
                            artist = targetArtist,
                            artistPosts = targetPosts,
                            isOwnProfile = targetArtistId == uid,
                            isFollowing = targetArtistId in followingIds,
                            isSubmitting = isSubmitting,
                            audioState = audioState,
                            onBack = { viewedArtistId = null },
                            onToggleFollow = stageViewModel::toggleFollow,
                            onMessageArtist = { artist ->
                                stageViewModel.startConversationAndOpen(artist) { convId ->
                                    viewedArtistId = null
                                    activeConversationId = convId
                                    currentTab = StageTab.INBOX
                                }
                            },
                            onOrderCommission = { artist, title, brief, disc, budget, deadline, onDone ->
                                stageViewModel.orderCommission(artist, title, brief, disc, budget, deadline) { convId ->
                                    onDone()
                                    viewedArtistId = null
                                    activeConversationId = convId
                                    currentTab = StageTab.INBOX
                                }
                            },
                            onSaveProfile = { handle, name, uni, disc, bio, avatar, open, price, summary, done ->
                                stageViewModel.updateProfile(handle, name, uni, disc, bio, avatar, open, price, summary, done)
                            },
                            onToggleAudio = audioPlayer::toggleTrack,
                            onSeekAudio = audioPlayer::seekToFraction,
                            onOpenAiStudio = { showAiSheet = true },
                            onSignOut = onSignOut
                        )
                    } else {
                        when (currentTab) {
                            StageTab.FEED -> {
                                FeedScreen(
                                    currentUserId = uid,
                                    artistsState = artistsState,
                                    postsState = postsState,
                                    followingIds = followingIds,
                                    likedPostIds = likedPostIds,
                                    commentsState = commentsState,
                                    audioState = audioState,
                                    onToggleLike = stageViewModel::toggleLike,
                                    onToggleFollow = stageViewModel::toggleFollow,
                                    onOpenComments = stageViewModel::selectCommentPost,
                                    onCloseComments = { stageViewModel.selectCommentPost(null) },
                                    onSubmitComment = stageViewModel::addComment,
                                    onDeletePost = stageViewModel::deletePost,
                                    onToggleAudio = audioPlayer::toggleTrack,
                                    onSeekAudio = audioPlayer::seekToFraction,
                                    onOpenArtistProfile = { artistId ->
                                        if (artistId == uid) currentTab = StageTab.PROFILE
                                        else viewedArtistId = artistId
                                    },
                                    onOrderCommission = { artistId ->
                                        viewedArtistId = artistId
                                    },
                                    onNavigateCreate = { currentTab = StageTab.CREATE },
                                    onOpenAiStudio = { showAiSheet = true }
                                )
                            }
                            StageTab.EXPLORE -> {
                                ExploreScreen(
                                    artistsState = artistsState,
                                    postsState = postsState,
                                    onOpenArtistProfile = { artistId ->
                                        if (artistId == uid) currentTab = StageTab.PROFILE
                                        else viewedArtistId = artistId
                                    },
                                    onOpenPostDetail = { post -> inspectedPost = post }
                                )
                            }
                            StageTab.CREATE -> {
                                CreatePostScreen(
                                    isSubmitting = isSubmitting,
                                    defaultDiscipline = myArtist?.discipline.orEmpty(),
                                    onPublish = { mediaType, title, caption, disc, artKey, audioKey, dur, commOpen, price ->
                                        stageViewModel.createPost(
                                            mediaType = mediaType,
                                            title = title,
                                            caption = caption,
                                            discipline = disc,
                                            artworkKey = artKey,
                                            audioTrackKey = audioKey,
                                            audioDurationSec = dur,
                                            commissionOpen = commOpen,
                                            commissionPriceUsd = price,
                                            onSuccess = { currentTab = StageTab.FEED }
                                        )
                                    },
                                    onOpenAiStudio = { showAiSheet = true }
                                )
                            }
                            StageTab.INBOX -> {
                                MessagesAndCommissionsScreen(
                                    currentUserId = uid,
                                    conversationsState = conversationsState,
                                    commissionsState = commissionsState,
                                    activeConversationId = activeConversationId,
                                    activeMessagesState = messagesState,
                                    isSubmitting = isSubmitting,
                                    onSelectConversation = { convId ->
                                        activeConversationId = convId
                                        stageViewModel.selectConversation(convId)
                                    },
                                    onSendMessage = stageViewModel::sendMessage,
                                    onUpdateCommissionStatus = stageViewModel::updateCommissionStatus,
                                    onExploreCreators = { currentTab = StageTab.EXPLORE }
                                )
                            }
                            StageTab.PROFILE -> {
                                val myPosts = remember(allPosts, uid) {
                                    allPosts.filter { it.authorId == uid }
                                }
                                ArtistProfileScreen(
                                    artist = myArtist,
                                    artistPosts = myPosts,
                                    isOwnProfile = true,
                                    isFollowing = false,
                                    isSubmitting = isSubmitting,
                                    audioState = audioState,
                                    onToggleFollow = {},
                                    onMessageArtist = {},
                                    onOrderCommission = { _, _, _, _, _, _, _ -> },
                                    onSaveProfile = { handle, name, uni, disc, bio, avatar, open, price, summary, done ->
                                        stageViewModel.updateProfile(handle, name, uni, disc, bio, avatar, open, price, summary, done)
                                    },
                                    onToggleAudio = audioPlayer::toggleTrack,
                                    onSeekAudio = audioPlayer::seekToFraction,
                                    onOpenAiStudio = { showAiSheet = true },
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedPost?.let { post ->
        Dialog(onDismissRequest = { inspectedPost = null }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (post.resolvedMediaType == MediaType.MUSIC) {
                        MusicTrackPlayerCard(
                            postId = post.id,
                            title = post.title,
                            artistName = post.authorName,
                            artworkKey = post.artworkKey,
                            durationSec = post.audioDurationSec,
                            playbackState = audioState,
                            onTogglePlay = {
                                audioPlayer.toggleTrack(post.id, post.audioTrackKey.ifBlank { "campus_nocturne" })
                            },
                            onSeekFraction = { audioPlayer.seekToFraction(post.id, it) },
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
                    Text(
                        text = post.title,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    Text(
                        text = "@${post.authorHandle} • ${post.discipline}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (post.caption.isNotBlank()) {
                        Text(
                            text = post.caption,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = {
                                val authorId = post.authorId
                                inspectedPost = null
                                if (authorId == uid) currentTab = StageTab.PROFILE
                                else viewedArtistId = authorId
                            },
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("View Artist")
                        }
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

    if (showAiSheet) {
        StageAiSheet(
            aiViewModel = aiViewModel,
            onDismiss = { showAiSheet = false }
        )
    }
}
