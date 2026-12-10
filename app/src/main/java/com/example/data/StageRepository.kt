package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StageRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> safeCollectionFlow(
        path: String,
        op: OperationType,
        flowProvider: (String) -> Flow<T>
    ): Flow<T> = flow {
        val uid = requireUserId()
        emitAll(
            flowProvider(uid).catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, op, path)
                }
                throw error
            }
        )
    }

    fun observeCampusArtists(): Flow<List<ArtistProfile>> =
        safeCollectionFlow("artists", OperationType.LIST) {
            db.collection("artists")
                .whereEqualTo("visibility", "campus")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ArtistProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.followersCount }
                }
        }

    fun observeMyArtist(userId: String): Flow<ArtistProfile?> =
        safeCollectionFlow("artists/$userId", OperationType.GET) {
            db.collection("artists").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            ArtistProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
        }

    fun observeFollowingIds(userId: String): Flow<Set<String>> =
        safeCollectionFlow("users/$userId/following", OperationType.LIST) {
            db.collection("users").document(userId).collection("following")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
        }

    fun observeLikedPostIds(userId: String): Flow<Set<String>> =
        safeCollectionFlow("users/$userId/likedPosts", OperationType.LIST) {
            db.collection("users").document(userId).collection("likedPosts")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
        }

    fun observeCampusPosts(): Flow<List<PortfolioPost>> =
        safeCollectionFlow("posts", OperationType.LIST) {
            db.collection("posts")
                .whereEqualTo("visibility", "campus")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PortfolioPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
        }

    fun observePostComments(postId: String): Flow<List<PostComment>> =
        safeCollectionFlow("posts/$postId/comments", OperationType.LIST) {
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("postId", postId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PostComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
        }

    fun observeConversations(userId: String): Flow<List<Conversation>> =
        safeCollectionFlow("conversations", OperationType.LIST) {
            db.collection("conversations")
                .whereArrayContains("participantIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Conversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
        }

    fun observeMessages(conversationId: String, userId: String): Flow<List<DirectMessage>> =
        safeCollectionFlow("conversations/$conversationId/messages", OperationType.LIST) {
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("participantIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DirectMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
        }

    fun observeCommissions(userId: String): Flow<List<CommissionOrder>> =
        safeCollectionFlow("commissions", OperationType.LIST) {
            db.collection("commissions")
                .whereArrayContains("participantIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CommissionOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
        }

    suspend fun createArtistProfile(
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
    ): Result<Unit> {
        val uid = user.uid
        val artistPath = "artists/$uid"
        return try {
            val cleanHandle = handle.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30)
            require(cleanHandle.length in 2..30) { "Username must be 2–30 letters, numbers, or underscores." }
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Please enter your name." }
            val cleanUni = university.trim().take(80).ifEmpty { "Campus Studio" }
            val cleanDisc = discipline.trim().take(50).ifEmpty { "Artist" }
            val cleanBio = bio.trim().take(300)
            val safePrice = if (openForCommissions) startingPriceUsd.coerceIn(0L, 5000L) else 0L
            val cleanSummary = if (openForCommissions) {
                commissionSummary.trim().take(250).ifEmpty { "Open for custom campus commissions." }
            } else {
                "Portfolio showcase only."
            }

            val artistRef = db.collection("artists").document(uid)
            val artistPayload = mapOf(
                "userId" to uid,
                "handle" to cleanHandle,
                "displayName" to cleanName,
                "university" to cleanUni,
                "discipline" to cleanDisc,
                "bio" to cleanBio,
                "avatarKey" to avatarKey.take(390_000).ifEmpty { "charcoal" },
                "openForCommissions" to openForCommissions,
                "startingPriceUsd" to safePrice,
                "commissionSummary" to cleanSummary,
                "visibility" to "campus",
                "followersCount" to 0L,
                "followingCount" to 0L,
                "postsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val privatePayload = mapOf(
                "userId" to uid,
                "email" to (user.email ?: "").take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val privateRef = db.collection("users").document(uid)
                .collection("private").document("account")

            db.runBatch { batch ->
                batch.set(artistRef, artistPayload)
                batch.set(privateRef, privatePayload)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, artistPath)
            Result.failure(e)
        }
    }

    suspend fun updateArtistProfile(
        handle: String,
        displayName: String,
        university: String,
        discipline: String,
        bio: String,
        avatarKey: String,
        openForCommissions: Boolean,
        startingPriceUsd: Long,
        commissionSummary: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "artists/$uid"
        return try {
            val cleanHandle = handle.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30)
            require(cleanHandle.length in 2..30) { "Username must be between 2 and 30 characters." }
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Name cannot be empty." }
            val cleanUni = university.trim().take(80).ifEmpty { "Campus Studio" }
            val cleanDisc = discipline.trim().take(50).ifEmpty { "Artist" }
            val cleanBio = bio.trim().take(300)
            val safePrice = if (openForCommissions) startingPriceUsd.coerceIn(0L, 5000L) else 0L
            val cleanSummary = if (openForCommissions) {
                commissionSummary.trim().take(250).ifEmpty { "Open for custom campus commissions." }
            } else {
                "Portfolio showcase only."
            }

            db.collection("artists").document(uid).update(
                mapOf(
                    "handle" to cleanHandle,
                    "displayName" to cleanName,
                    "university" to cleanUni,
                    "discipline" to cleanDisc,
                    "bio" to cleanBio,
                    "avatarKey" to avatarKey.take(390_000),
                    "openForCommissions" to openForCommissions,
                    "startingPriceUsd" to safePrice,
                    "commissionSummary" to cleanSummary,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createPost(
        author: ArtistProfile,
        mediaType: MediaType,
        title: String,
        caption: String,
        discipline: String,
        artworkKey: String,
        audioTrackKey: String,
        audioDurationSec: Long,
        commissionOpen: Boolean,
        commissionPriceUsd: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val postRef = db.collection("posts").document()
        return try {
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Please enter a title for your work." }
            val cleanCaption = caption.trim().take(500)
            val cleanDiscipline = discipline.trim().take(50).ifEmpty { author.discipline }
            val cleanArtwork = artworkKey.take(390_000).ifEmpty {
                if (mediaType == MediaType.MUSIC) "vinyl" else "charcoal"
            }
            val cleanAudio = if (mediaType == MediaType.MUSIC) audioTrackKey.take(100) else ""
            val safeDur = if (mediaType == MediaType.MUSIC) audioDurationSec.coerceIn(0L, 600L) else 0L
            val safePrice = if (commissionOpen) commissionPriceUsd.coerceIn(0L, 5000L) else 0L

            val postPayload = mapOf(
                "authorId" to uid,
                "authorName" to author.displayName.take(60).ifEmpty { "Campus Artist" },
                "authorHandle" to author.handle.take(30).ifEmpty { "artist" },
                "authorDiscipline" to author.discipline.take(50).ifEmpty { "Sketch & Fine Art" },
                "authorAvatarKey" to author.avatarKey.take(390_000).ifEmpty { "charcoal" },
                "mediaType" to mediaType.raw,
                "title" to cleanTitle,
                "caption" to cleanCaption,
                "discipline" to cleanDiscipline,
                "artworkKey" to cleanArtwork,
                "audioTrackKey" to cleanAudio,
                "audioDurationSec" to safeDur,
                "commissionOpen" to commissionOpen,
                "commissionPriceUsd" to safePrice,
                "visibility" to "campus",
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val artistRef = db.collection("artists").document(uid)
            db.runBatch { batch ->
                batch.set(postRef, postPayload)
                batch.update(
                    artistRef,
                    mapOf(
                        "postsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, postRef.path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val postRef = db.collection("posts").document(postId)
        return try {
            val artistRef = db.collection("artists").document(uid)
            db.runBatch { batch ->
                batch.delete(postRef)
                batch.update(
                    artistRef,
                    mapOf(
                        "postsCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, postRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(postId: String, currentlyLiked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val likeRef = db.collection("users").document(uid).collection("likedPosts").document(postId)
        val postRef = db.collection("posts").document(postId)
        return try {
            db.runBatch { batch ->
                if (currentlyLiked) {
                    batch.delete(likeRef)
                    batch.update(
                        postRef,
                        mapOf(
                            "likesCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.set(
                        likeRef,
                        mapOf(
                            "userId" to uid,
                            "postId" to postId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.update(
                        postRef,
                        mapOf(
                            "likesCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, postRef.path)
            Result.failure(e)
        }
    }

    suspend fun addComment(postId: String, author: ArtistProfile, text: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanText = text.trim().take(300)
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Comment cannot be empty"))
        val commentRef = db.collection("posts").document(postId).collection("comments").document()
        val postRef = db.collection("posts").document(postId)
        return try {
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to author.displayName.take(60).ifEmpty { "Campus Member" },
                "authorHandle" to author.handle.take(30).ifEmpty { "member" },
                "postId" to postId,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.runBatch { batch ->
                batch.set(commentRef, payload)
                batch.update(
                    postRef,
                    mapOf(
                        "commentsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, commentRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(artistId: String, currentlyFollowing: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid == artistId) return Result.success(Unit)
        val followingRef = db.collection("users").document(uid).collection("following").document(artistId)
        val myArtistRef = db.collection("artists").document(uid)
        val targetArtistRef = db.collection("artists").document(artistId)
        return try {
            db.runBatch { batch ->
                if (currentlyFollowing) {
                    batch.delete(followingRef)
                    batch.update(
                        myArtistRef,
                        mapOf(
                            "followingCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.update(
                        targetArtistRef,
                        mapOf(
                            "followersCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.set(
                        followingRef,
                        mapOf(
                            "artistId" to artistId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.update(
                        myArtistRef,
                        mapOf(
                            "followingCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.update(
                        targetArtistRef,
                        mapOf(
                            "followersCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, targetArtistRef.path)
            Result.failure(e)
        }
    }

    fun deterministicConversationId(uidA: String, uidB: String): String {
        val sorted = listOf(uidA, uidB).sorted()
        return "conv_${sorted[0]}_${sorted[1]}".take(128)
    }

    suspend fun startOrGetConversation(
        me: ArtistProfile,
        other: ArtistProfile
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid == other.userId) return Result.failure(IllegalArgumentException("Cannot message yourself"))
        val convId = deterministicConversationId(uid, other.userId)
        val convRef = db.collection("conversations").document(convId)
        return try {
            val snap = convRef.get().await()
            if (!snap.exists()) {
                val sortedIds = listOf(uid, other.userId).sorted()
                convRef.set(
                    mapOf(
                        "participantIds" to sortedIds,
                        "participantNames" to mapOf(
                            uid to me.displayName.take(60),
                            other.userId to other.displayName.take(60)
                        ),
                        "participantHandles" to mapOf(
                            uid to me.handle.take(30),
                            other.userId to other.handle.take(30)
                        ),
                        "lastMessage" to "Started a studio conversation",
                        "lastSenderId" to uid,
                        "hasActiveCommission" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, convRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversationId: String,
        participantIds: List<String>,
        sender: ArtistProfile,
        text: String,
        messageType: MessageType = MessageType.TEXT,
        commissionId: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanText = text.trim().take(600)
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty"))
        val convRef = db.collection("conversations").document(conversationId)
        val msgRef = convRef.collection("messages").document()
        return try {
            val msgPayload = buildMap<String, Any> {
                put("participantIds", participantIds)
                put("senderId", uid)
                put("senderName", sender.displayName.take(60).ifEmpty { "Stage Member" })
                put("text", cleanText)
                put("messageType", messageType.raw)
                if (!commissionId.isNullOrBlank()) {
                    put("commissionId", commissionId.take(128))
                }
                put("createdAt", FieldValue.serverTimestamp())
            }
            db.runBatch { batch ->
                batch.set(msgRef, msgPayload)
                batch.update(
                    convRef,
                    mapOf(
                        "lastMessage" to cleanText.take(300),
                        "lastSenderId" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun createCommissionOrder(
        client: ArtistProfile,
        artist: ArtistProfile,
        title: String,
        brief: String,
        discipline: String,
        budgetUsd: Long,
        deadlineLabel: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid == artist.userId) {
            return Result.failure(IllegalArgumentException("You cannot order a commission from yourself."))
        }
        val cleanTitle = title.trim().take(100)
        val cleanBrief = brief.trim().take(600)
        require(cleanTitle.isNotEmpty()) { "Commission title is required." }
        require(cleanBrief.isNotEmpty()) { "Please describe what you need." }
        val safeBudget = budgetUsd.coerceIn(5L, 5000L)
        val cleanDeadline = deadlineLabel.trim().take(40).ifEmpty { "7 days" }
        val convId = deterministicConversationId(uid, artist.userId)
        val convRef = db.collection("conversations").document(convId)
        val commRef = db.collection("commissions").document()
        val msgRef = convRef.collection("messages").document()

        return try {
            val existingConv = convRef.get().await()
            val sortedIds = listOf(uid, artist.userId).sorted()
            val summaryMsg = "Commission Request: $cleanTitle ($$safeBudget • $cleanDeadline)"

            db.runBatch { batch ->
                if (!existingConv.exists()) {
                    batch.set(
                        convRef,
                        mapOf(
                            "participantIds" to sortedIds,
                            "participantNames" to mapOf(
                                uid to client.displayName.take(60),
                                artist.userId to artist.displayName.take(60)
                            ),
                            "participantHandles" to mapOf(
                                uid to client.handle.take(30),
                                artist.userId to artist.handle.take(30)
                            ),
                            "lastMessage" to summaryMsg.take(300),
                            "lastSenderId" to uid,
                            "hasActiveCommission" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.update(
                        convRef,
                        mapOf(
                            "lastMessage" to summaryMsg.take(300),
                            "lastSenderId" to uid,
                            "hasActiveCommission" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                batch.set(
                    commRef,
                    mapOf(
                        "clientId" to uid,
                        "clientName" to client.displayName.take(60),
                        "artistId" to artist.userId,
                        "artistName" to artist.displayName.take(60),
                        "participantIds" to listOf(uid, artist.userId),
                        "title" to cleanTitle,
                        "brief" to cleanBrief,
                        "discipline" to discipline.trim().take(50).ifEmpty { artist.discipline },
                        "budgetUsd" to safeBudget,
                        "deadlineLabel" to cleanDeadline,
                        "status" to CommissionStatus.REQUESTED.raw,
                        "conversationId" to convId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                batch.set(
                    msgRef,
                    mapOf(
                        "participantIds" to sortedIds,
                        "senderId" to uid,
                        "senderName" to client.displayName.take(60),
                        "text" to "$summaryMsg\n$cleanBrief".take(600),
                        "messageType" to MessageType.COMMISSION_REQUEST.raw,
                        "commissionId" to commRef.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, commRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateCommissionStatus(
        commission: CommissionOrder,
        newStatus: CommissionStatus,
        actor: ArtistProfile
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val commRef = db.collection("commissions").document(commission.id)
        val convRef = db.collection("conversations").document(commission.conversationId)
        val msgRef = convRef.collection("messages").document()
        return try {
            val statusUpdateText = "Commission \"${commission.title}\" updated to ${newStatus.label} by ${actor.displayName}."
            val isTerminal = newStatus == CommissionStatus.COMPLETED || newStatus == CommissionStatus.DECLINED
            db.runBatch { batch ->
                batch.update(
                    commRef,
                    mapOf(
                        "status" to newStatus.raw,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    convRef,
                    mapOf(
                        "lastMessage" to statusUpdateText.take(300),
                        "lastSenderId" to uid,
                        "hasActiveCommission" to !isTerminal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    msgRef,
                    mapOf(
                        "participantIds" to commission.participantIds.sorted(),
                        "senderId" to uid,
                        "senderName" to actor.displayName.take(60),
                        "text" to statusUpdateText.take(600),
                        "messageType" to MessageType.COMMISSION_UPDATE.raw,
                        "commissionId" to commission.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, commRef.path)
            Result.failure(e)
        }
    }
}
