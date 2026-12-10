package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioPlaybackState
import com.example.data.ArtistProfile
import com.example.data.MediaType
import com.example.data.PortfolioPost
import com.example.data.PostComment
import com.example.data.UiState
import com.example.ui.components.ArtistAvatar
import com.example.ui.components.DoubleTapHeartOverlay
import com.example.ui.components.MusicTrackPlayerCard
import com.example.ui.components.StageArtworkImage
import com.example.ui.components.StageEmptyState
import com.example.ui.theme.StageChampagneGold
import com.example.ui.theme.StageCrimsonLike
import com.example.ui.theme.StageEditorialSerif
import com.google.firebase.Timestamp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale

enum class FeedFilter(val label: String) {
    ALL("For You"),
    ARTWORK("Artwork"),
    MUSIC("Music"),
    COMMISSIONS("Commissions")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    currentUserId: String,
    artistsState: UiState<List<ArtistProfile>>,
    postsState: UiState<List<PortfolioPost>>,
    followingIds: Set<String>,
    likedPostIds: Set<String>,
    commentsState: UiState<List<PostComment>>,
    audioState: AudioPlaybackState,
    onToggleLike: (String) -> Unit,
    onToggleFollow: (String) -> Unit,
    onOpenComments: (String) -> Unit,
    onCloseComments: () -> Unit,
    onSubmitComment: (String, String, () -> Unit) -> Unit,
    onDeletePost: (String) -> Unit,
    onToggleAudio: (String, String) -> Unit,
    onSeekAudio: (String, Float) -> Unit,
    onOpenArtistProfile: (String) -> Unit,
    onOrderCommission: (String) -> Unit,
    onNavigateCreate: () -> Unit,
    onOpenAiStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(FeedFilter.ALL) }
    var activeCommentPost by remember { mutableStateOf<PortfolioPost?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Instagram-style Top App Bar
        Row(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Stage",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = StageEditorialSerif,
                    fontSize = 26.sp
                )
            )

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenAiStudio)
                    .testTag("feed_ai_studio_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Open Stage Studio AI",
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "AI Studio",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)

        when (postsState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                StageEmptyState(
                    icon = Icons.Outlined.Brush,
                    title = "Could not load campus feed",
                    subtitle = postsState.message
                )
            }
            is UiState.Success -> {
                val allPosts = postsState.data
                val filteredPosts = remember(allPosts, selectedFilter) {
                    when (selectedFilter) {
                        FeedFilter.ALL -> allPosts
                        FeedFilter.ARTWORK -> allPosts.filter { it.resolvedMediaType == MediaType.ARTWORK }
                        FeedFilter.MUSIC -> allPosts.filter { it.resolvedMediaType == MediaType.MUSIC }
                        FeedFilter.COMMISSIONS -> allPosts.filter { it.commissionOpen }
                    }
                }
                val artists = (artistsState as? UiState.Success)?.data.orEmpty()

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    // Campus Creators Spotlight Strip (Stories-style row)
                    if (artists.isNotEmpty()) {
                        item(key = "stories_strip") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(artists, key = { it.userId }) { artist ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(72.dp)
                                            .clickable { onOpenArtistProfile(artist.userId) }
                                            .testTag("story_artist_${artist.userId}")
                                    ) {
                                        ArtistAvatar(
                                            avatarKey = artist.avatarKey,
                                            displayName = artist.displayName,
                                            size = 62.dp,
                                            highlightRing = artist.openForCommissions
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = if (artist.userId == currentUserId) "You" else artist.displayName.substringBefore(" "),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        }
                    }

                    // Filter Chips
                    item(key = "filter_chips") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(FeedFilter.entries) { filter ->
                                FilterChip(
                                    selected = selectedFilter == filter,
                                    onClick = { selectedFilter = filter },
                                    label = { Text(filter.label) },
                                    modifier = Modifier.testTag("feed_filter_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }

                    if (filteredPosts.isEmpty()) {
                        item(key = "empty_feed") {
                            StageEmptyState(
                                icon = Icons.Outlined.Brush,
                                title = "The stage is ready",
                                subtitle = "Publish your first sketch, painting, or music track to inspire creators across campus.",
                                actionLabel = "Share Your First Work",
                                onAction = onNavigateCreate
                            )
                        }
                    } else {
                        items(filteredPosts, key = { it.id }) { post ->
                            FeedPostCard(
                                post = post,
                                isOwnPost = post.authorId == currentUserId,
                                isLiked = post.id in likedPostIds,
                                isFollowing = post.authorId in followingIds,
                                audioState = audioState,
                                onToggleLike = { onToggleLike(post.id) },
                                onToggleFollow = { onToggleFollow(post.authorId) },
                                onOpenComments = {
                                    activeCommentPost = post
                                    onOpenComments(post.id)
                                },
                                onDeletePost = { onDeletePost(post.id) },
                                onToggleAudio = {
                                    onToggleAudio(post.id, post.audioTrackKey.ifBlank { "campus_nocturne" })
                                },
                                onSeekAudio = { fraction -> onSeekAudio(post.id, fraction) },
                                onOpenArtist = { onOpenArtistProfile(post.authorId) },
                                onOrderCommission = { onOrderCommission(post.authorId) }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                thickness = 0.5.dp
                            )
                        }
                    }
                }
            }
        }
    }

    // Comments Bottom Sheet
    activeCommentPost?.let { post ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var commentInput by remember { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = {
                activeCommentPost = null
                onCloseComments()
            },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Comments on ${post.title}",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(12.dp))
                when (commentsState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                    }
                    is UiState.Error -> {
                        Text(
                            text = commentsState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    is UiState.Success -> {
                        if (commentsState.data.isEmpty()) {
                            Text(
                                text = "No comments yet. Leave constructive feedback!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(commentsState.data, key = { it.id }) { comment ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        ArtistAvatar(
                                            avatarKey = "",
                                            displayName = comment.authorName,
                                            size = 32.dp
                                        )
                                        Column {
                                            Text(
                                                text = "@${comment.authorHandle}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = comment.text,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = commentInput,
                        onValueChange = { commentInput = it.take(300) },
                        placeholder = { Text("Add a comment...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("comment_input")
                    )
                    IconButton(
                        onClick = {
                            onSubmitComment(post.id, commentInput) {
                                commentInput = ""
                            }
                        },
                        enabled = commentInput.isNotBlank(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("send_comment_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send comment",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedPostCard(
    post: PortfolioPost,
    isOwnPost: Boolean,
    isLiked: Boolean,
    isFollowing: Boolean,
    audioState: AudioPlaybackState,
    onToggleLike: () -> Unit,
    onToggleFollow: () -> Unit,
    onOpenComments: () -> Unit,
    onDeletePost: () -> Unit,
    onToggleAudio: () -> Unit,
    onSeekAudio: (Float) -> Unit,
    onOpenArtist: () -> Unit,
    onOrderCommission: () -> Unit
) {
    var showHeartOverlay by remember { mutableStateOf(false) }

    LaunchedEffect(showHeartOverlay) {
        if (showHeartOverlay) {
            delay(750)
            showHeartOverlay = false
        }
    }

    val likeScale by animateFloatAsState(
        targetValue = if (isLiked) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "likeScale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
    ) {
        // Post Author Header (Instagram style)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenArtist)
            ) {
                ArtistAvatar(
                    avatarKey = post.authorAvatarKey,
                    displayName = post.authorName,
                    size = 38.dp,
                    highlightRing = post.commissionOpen
                )
                Column {
                    Text(
                        text = post.authorName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@${post.authorHandle} • ${post.discipline}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isOwnPost) {
                IconButton(
                    onClick = onDeletePost,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete post",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Surface(
                    color = if (isFollowing) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onToggleFollow)
                ) {
                    Text(
                        text = if (isFollowing) "Following" else "Follow",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isFollowing) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Media Surface: Artwork or Music Player
        if (post.resolvedMediaType == MediaType.MUSIC) {
            MusicTrackPlayerCard(
                postId = post.id,
                title = post.title,
                artistName = post.authorName,
                artworkKey = post.artworkKey,
                durationSec = post.audioDurationSec,
                playbackState = audioState,
                onTogglePlay = onToggleAudio,
                onSeekFraction = onSeekAudio,
                onDoubleTap = {
                    showHeartOverlay = true
                    if (!isLiked) onToggleLike()
                },
                showHeartOverlay = showHeartOverlay
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .pointerInput(post.id, isLiked) {
                        detectTapGestures(
                            onDoubleTap = {
                                showHeartOverlay = true
                                if (!isLiked) onToggleLike()
                            }
                        )
                    }
            ) {
                StageArtworkImage(
                    artworkKey = post.artworkKey,
                    contentDescription = post.title,
                    modifier = Modifier.fillMaxSize()
                )
                DoubleTapHeartOverlay(
                    visible = showHeartOverlay,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        // Action Bar (Like, Comment, Commission CTA)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("like_button_${post.id}")
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike" else "Like",
                        tint = if (isLiked) StageCrimsonLike else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.scale(likeScale)
                    )
                }
                Text(
                    text = "${post.likesCount}",
                    style = MaterialTheme.typography.labelLarge
                )

                Spacer(Modifier.width(8.dp))

                IconButton(
                    onClick = onOpenComments,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("comment_button_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChatBubbleOutline,
                        contentDescription = "Comments"
                    )
                }
                Text(
                    text = "${post.commentsCount}",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            if (post.commissionOpen && !isOwnPost) {
                Surface(
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, StageChampagneGold.copy(alpha = 0.55f)),
                    color = StageChampagneGold.copy(alpha = 0.1f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onOrderCommission)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Handshake,
                            contentDescription = null,
                            tint = StageChampagneGold,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Commission • $${post.commissionPriceUsd}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Title, Caption & Timestamp
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = post.title,
                style = MaterialTheme.typography.titleMedium
            )
            if (post.caption.isNotBlank()) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                            append("@${post.authorHandle} ")
                        }
                        append(post.caption)
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Text(
                text = formatRelativeTimestamp(post.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatRelativeTimestamp(ts: Timestamp?): String {
    if (ts == null) return "Just now"
    val formatter = SimpleDateFormat("MMM d • h:mm a", Locale.getDefault())
    return formatter.format(ts.toDate())
}
