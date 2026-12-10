package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ArtistProfile
import com.example.data.CommissionOrder
import com.example.data.CommissionStatus
import com.example.data.Conversation
import com.example.data.DirectMessage
import com.example.data.MediaType
import com.example.data.MessageType
import com.example.data.PortfolioPost
import com.example.data.PostComment
import com.example.data.StageRepository
import com.example.data.UiState
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class StageViewModel(
    private val repository: StageRepository,
    val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "StageViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val artistsState: StateFlow<UiState<List<ArtistProfile>>> =
        repository.observeCampusArtists().toUiState("campus artists")

    val myArtistState: StateFlow<UiState<ArtistProfile?>> =
        repository.observeMyArtist(currentUserId).toUiState("artist profile")

    val postsState: StateFlow<UiState<List<PortfolioPost>>> =
        repository.observeCampusPosts().toUiState("campus feed")

    val followingIds: StateFlow<Set<String>> =
        repository.observeFollowingIds(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val likedPostIds: StateFlow<Set<String>> =
        repository.observeLikedPostIds(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        repository.observeConversations(currentUserId).toUiState("conversations")

    val commissionsState: StateFlow<UiState<List<CommissionOrder>>> =
        repository.observeCommissions(currentUserId).toUiState("commissions")

    private val _activeCommentPostId = MutableStateFlow<String?>(null)
    val activeCommentsState: StateFlow<UiState<List<PostComment>>> =
        _activeCommentPostId.flatMapLatest { postId ->
            if (postId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observePostComments(postId)
                    .map<List<PostComment>, UiState<List<PostComment>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                        emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Failed to load comments"))
                    }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeMessagesState: StateFlow<UiState<List<DirectMessage>>> =
        _activeConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(convId, currentUserId)
                    .map<List<DirectMessage>, UiState<List<DirectMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                        emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Failed to load messages"))
                    }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    fun createProfile(
        user: FirebaseUser,
        handle: String,
        displayName: String,
        university: String,
        discipline: String,
        bio: String,
        avatarKey: String,
        openForCommissions: Boolean,
        startingPriceUsd: Long,
        commissionSummary: String
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.createArtistProfile(
                user = user,
                handle = handle,
                displayName = displayName,
                university = university,
                discipline = discipline,
                bio = bio,
                avatarKey = avatarKey,
                openForCommissions = openForCommissions,
                startingPriceUsd = startingPriceUsd,
                commissionSummary = commissionSummary
            ).onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to create studio profile."
            }
            _isSubmitting.value = false
        }
    }

    fun selectCommentPost(postId: String?) {
        _activeCommentPostId.value = postId
    }

    fun selectConversation(conversationId: String?) {
        _activeConversationId.value = conversationId
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    private fun requireMyArtist(): ArtistProfile? {
        val me = (myArtistState.value as? UiState.Success)?.data
        if (me == null) {
            _bannerMessage.value = "Setting up your studio profile—please try again in a moment."
        }
        return me
    }

    fun toggleLike(postId: String) {
        val liked = postId in likedPostIds.value
        viewModelScope.launch {
            repository.toggleLike(postId, liked).onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Could not update like."
            }
        }
    }

    fun addComment(postId: String, text: String, onDone: () -> Unit = {}) {
        val me = requireMyArtist() ?: return
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.addComment(postId, me, text)
                .onSuccess { onDone() }
                .onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Failed to post comment."
                }
            _isSubmitting.value = false
        }
    }

    fun toggleFollow(artistId: String) {
        val following = artistId in followingIds.value
        viewModelScope.launch {
            repository.toggleFollow(artistId, following).onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to update follow status."
            }
        }
    }

    fun createPost(
        mediaType: MediaType,
        title: String,
        caption: String,
        discipline: String,
        artworkKey: String,
        audioTrackKey: String,
        audioDurationSec: Long,
        commissionOpen: Boolean,
        commissionPriceUsd: Long,
        onSuccess: () -> Unit
    ) {
        val me = requireMyArtist() ?: return
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.createPost(
                author = me,
                mediaType = mediaType,
                title = title,
                caption = caption,
                discipline = discipline,
                artworkKey = artworkKey,
                audioTrackKey = audioTrackKey,
                audioDurationSec = audioDurationSec,
                commissionOpen = commissionOpen,
                commissionPriceUsd = commissionPriceUsd
            ).onSuccess {
                _bannerMessage.value = "Published to Stage campus feed."
                onSuccess()
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to publish post."
            }
            _isSubmitting.value = false
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(postId).onSuccess {
                _bannerMessage.value = "Work removed from portfolio."
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Unable to delete post."
            }
        }
    }

    fun updateProfile(
        handle: String,
        displayName: String,
        university: String,
        discipline: String,
        bio: String,
        avatarKey: String,
        openForCommissions: Boolean,
        startingPriceUsd: Long,
        commissionSummary: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.updateArtistProfile(
                handle = handle,
                displayName = displayName,
                university = university,
                discipline = discipline,
                bio = bio,
                avatarKey = avatarKey,
                openForCommissions = openForCommissions,
                startingPriceUsd = startingPriceUsd,
                commissionSummary = commissionSummary
            ).onSuccess {
                _bannerMessage.value = "Studio profile updated."
                onSuccess()
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to update profile."
            }
            _isSubmitting.value = false
        }
    }

    fun startConversationAndOpen(otherArtist: ArtistProfile, onOpened: (String) -> Unit) {
        val me = requireMyArtist() ?: return
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.startOrGetConversation(me, otherArtist)
                .onSuccess { convId ->
                    _activeConversationId.value = convId
                    onOpened(convId)
                }
                .onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Could not start conversation."
                }
            _isSubmitting.value = false
        }
    }

    fun sendMessage(conversation: Conversation, text: String, onSent: () -> Unit = {}) {
        val me = requireMyArtist() ?: return
        viewModelScope.launch {
            repository.sendMessage(
                conversationId = conversation.id,
                participantIds = conversation.participantIds,
                sender = me,
                text = text,
                messageType = MessageType.TEXT
            ).onSuccess { onSent() }
                .onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Failed to send message."
                }
        }
    }

    fun orderCommission(
        artist: ArtistProfile,
        title: String,
        brief: String,
        discipline: String,
        budgetUsd: Long,
        deadlineLabel: String,
        onOrdered: (String) -> Unit
    ) {
        val me = requireMyArtist() ?: return
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.createCommissionOrder(
                client = me,
                artist = artist,
                title = title,
                brief = brief,
                discipline = discipline,
                budgetUsd = budgetUsd,
                deadlineLabel = deadlineLabel
            ).onSuccess { convId ->
                _bannerMessage.value = "Commission request sent to ${artist.displayName}."
                _activeConversationId.value = convId
                onOrdered(convId)
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Could not submit commission."
            }
            _isSubmitting.value = false
        }
    }

    fun updateCommissionStatus(commission: CommissionOrder, newStatus: CommissionStatus) {
        val me = requireMyArtist() ?: return
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.updateCommissionStatus(commission, newStatus, me)
                .onSuccess {
                    _bannerMessage.value = "Commission marked ${newStatus.label}."
                }
                .onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Unable to update status."
                }
            _isSubmitting.value = false
        }
    }
}
