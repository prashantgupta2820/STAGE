package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ArtistProfile
import com.example.data.MediaType
import com.example.data.PortfolioPost
import com.example.data.StageDisciplines
import com.example.data.UiState
import com.example.ui.components.ArtistAvatar
import com.example.ui.components.StageArtworkImage
import com.example.ui.components.StageEmptyState
import com.example.ui.theme.StageChampagneGold

@Composable
fun ExploreScreen(
    artistsState: UiState<List<ArtistProfile>>,
    postsState: UiState<List<PortfolioPost>>,
    onOpenArtistProfile: (String) -> Unit,
    onOpenPostDetail: (PortfolioPost) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedDiscipline by remember { mutableStateOf("All") }

    val disciplines = remember { listOf("All") + StageDisciplines.ALL }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Discover Campus Talent",
                style = MaterialTheme.typography.headlineMedium
            )
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search artists, @handles, music, sketches...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explore_search_input")
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(disciplines) { disc ->
                    FilterChip(
                        selected = selectedDiscipline == disc,
                        onClick = { selectedDiscipline = disc },
                        label = { Text(disc) }
                    )
                }
            }
        }

        val artists = (artistsState as? UiState.Success)?.data.orEmpty()
        val posts = (postsState as? UiState.Success)?.data.orEmpty()

        val standardCategories = remember { setOf("Artist", "Music", "Dancer") }

        val filteredArtists = remember(artists, searchQuery, selectedDiscipline) {
            artists.filter { artist ->
                val matchesDisc = when (selectedDiscipline) {
                    "All" -> true
                    "Other" -> artist.discipline !in standardCategories
                    else -> artist.discipline == selectedDiscipline
                }
                val q = searchQuery.trim().lowercase()
                val matchesQuery = q.isEmpty() ||
                    artist.displayName.lowercase().contains(q) ||
                    artist.handle.lowercase().contains(q) ||
                    artist.university.lowercase().contains(q) ||
                    artist.discipline.lowercase().contains(q)
                matchesDisc && matchesQuery
            }
        }

        val filteredPosts = remember(posts, searchQuery, selectedDiscipline) {
            posts.filter { post ->
                val matchesDisc = when (selectedDiscipline) {
                    "All" -> true
                    "Other" -> post.discipline !in standardCategories
                    else -> post.discipline == selectedDiscipline
                }
                val q = searchQuery.trim().lowercase()
                val matchesQuery = q.isEmpty() ||
                    post.title.lowercase().contains(q) ||
                    post.authorName.lowercase().contains(q) ||
                    post.caption.lowercase().contains(q)
                matchesDisc && matchesQuery
            }
        }

        if (artistsState is UiState.Loading || postsState is UiState.Loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Featured Campus Artists Open for Commissions
                item(key = "creators_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Artists & Commissions",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        if (filteredArtists.isEmpty()) {
                            Text(
                                text = "No matching campus creators found.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(filteredArtists, key = { it.userId }) { artist ->
                                    ExploreArtistCard(
                                        artist = artist,
                                        onClick = { onOpenArtistProfile(artist.userId) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Portfolio Grid
                item(key = "works_header") {
                    Text(
                        text = "Campus Portfolio Works",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                if (filteredPosts.isEmpty()) {
                    item(key = "empty_explore") {
                        StageEmptyState(
                            icon = Icons.Outlined.Explore,
                            title = "No works in this category yet",
                            subtitle = "Switch filters or publish your own artwork or music track to appear in Explore."
                        )
                    }
                } else {
                    val rows = filteredPosts.chunked(3)
                    items(rows.size) { rowIdx ->
                        val rowItems = rows[rowIdx]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowItems.forEach { post ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenPostDetail(post) }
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
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreArtistCard(
    artist: ArtistProfile,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(196.dp)
            .clickable(onClick = onClick)
            .testTag("explore_artist_${artist.userId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ArtistAvatar(
                    avatarKey = artist.avatarKey,
                    displayName = artist.displayName,
                    size = 44.dp,
                    highlightRing = artist.openForCommissions
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = artist.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@${artist.handle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = artist.discipline,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = artist.university,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (artist.openForCommissions) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Handshake,
                        contentDescription = null,
                        tint = StageChampagneGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "From $${artist.startingPriceUsd}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
