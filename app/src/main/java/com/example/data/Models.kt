package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MediaType(val raw: String, val label: String) {
    ARTWORK("ARTWORK", "Artwork"),
    MUSIC("MUSIC", "Music Track");

    companion object {
        fun fromRaw(raw: String): MediaType =
            entries.firstOrNull { it.raw == raw } ?: ARTWORK
    }
}

enum class CommissionStatus(val raw: String, val label: String) {
    REQUESTED("REQUESTED", "Requested"),
    ACCEPTED("ACCEPTED", "Accepted"),
    IN_PROGRESS("IN_PROGRESS", "In Progress"),
    COMPLETED("COMPLETED", "Completed"),
    DECLINED("DECLINED", "Declined");

    companion object {
        fun fromRaw(raw: String): CommissionStatus =
            entries.firstOrNull { it.raw == raw } ?: REQUESTED
    }
}

enum class MessageType(val raw: String) {
    TEXT("TEXT"),
    COMMISSION_REQUEST("COMMISSION_REQUEST"),
    COMMISSION_UPDATE("COMMISSION_UPDATE");

    companion object {
        fun fromRaw(raw: String): MessageType =
            entries.firstOrNull { it.raw == raw } ?: TEXT
    }
}

object StageDisciplines {
    val ALL = listOf(
        "Artist",
        "Music",
        "Dancer",
        "Other"
    )
}

@Keep
@IgnoreExtraProperties
data class ArtistProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val handle: String = "",
    val displayName: String = "",
    val university: String = "Campus Studio",
    val discipline: String = "Artist",
    val bio: String = "",
    val avatarKey: String = "charcoal",
    val openForCommissions: Boolean = true,
    val startingPriceUsd: Long = 35L,
    val commissionSummary: String = "Custom campus artwork & studio commissions.",
    val visibility: String = "campus",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val postsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PortfolioPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorDiscipline: String = "",
    val authorAvatarKey: String = "charcoal",
    val mediaType: String = MediaType.ARTWORK.raw,
    val title: String = "",
    val caption: String = "",
    val discipline: String = "Artist",
    val artworkKey: String = "charcoal",
    val audioTrackKey: String = "",
    val audioDurationSec: Long = 0L,
    val commissionOpen: Boolean = false,
    val commissionPriceUsd: Long = 0L,
    val visibility: String = "campus",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedMediaType: MediaType
        get() = MediaType.fromRaw(mediaType)
}

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val postId: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val participantHandles: Map<String, String> = emptyMap(),
    val lastMessage: String = "",
    val lastSenderId: String = "",
    val hasActiveCommission: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val messageType: String = MessageType.TEXT.raw,
    val commissionId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommissionOrder(
    @DocumentId val id: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val artistId: String = "",
    val artistName: String = "",
    val participantIds: List<String> = emptyList(),
    val title: String = "",
    val brief: String = "",
    val discipline: String = "",
    val budgetUsd: Long = 35L,
    val deadlineLabel: String = "7 days",
    val status: String = CommissionStatus.REQUESTED.raw,
    val conversationId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedStatus: CommissionStatus
        get() = CommissionStatus.fromRaw(status)
}
