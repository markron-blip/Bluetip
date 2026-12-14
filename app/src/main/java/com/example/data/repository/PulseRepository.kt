package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.error.OperationType
import com.example.data.error.handleFirestoreError
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.ChatUtils
import com.example.data.model.CreatorLocation
import com.example.data.model.FollowerRef
import com.example.data.model.FollowingRef
import com.example.data.model.LikedPostRef
import com.example.data.model.MediaType
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.model.PublicProfile
import com.example.data.model.SavedPostRef
import com.example.data.model.Story
import com.example.data.model.StoryBackgroundStyle
import com.example.data.model.StoryMediaType
import com.example.data.model.StoryView
import com.example.data.model.StudioMediaPreset
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

class PulseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.wrapFirestoreErrors(
        operationType: OperationType,
        path: String,
        expectedUid: String? = null
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- REALTIME STREAMS ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .wrapFirestoreErrors(OperationType.GET, path, userId)
        )
    }

    fun observePublicPosts(): Flow<List<Post>> = flow {
        val uid = requireUserId()
        val path = "posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeAllPublicProfiles(): Flow<List<PublicProfile>> = flow {
        val uid = requireUserId()
        val path = "public_profiles"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeSharedCreatorLocations(): Flow<List<CreatorLocation>> = flow {
        val uid = requireUserId()
        val path = "creator_locations"
        emitAll(
            db.collection(path)
                .whereEqualTo("sharingLocation", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CreatorLocation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMySharedLocation(userId: String): Flow<CreatorLocation?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "creator_locations/$userId"
        emitAll(
            db.collection("creator_locations").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(CreatorLocation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .wrapFirestoreErrors(OperationType.GET, path, userId)
        )
    }

    fun observeLikedPostRefs(userId: String): Flow<List<LikedPostRef>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/liked_posts"
        emitAll(
            db.collection("users").document(userId).collection("liked_posts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LikedPostRef::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeSavedPostRefs(userId: String): Flow<List<SavedPostRef>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/saved_posts"
        emitAll(
            db.collection("users").document(userId).collection("saved_posts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SavedPostRef::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeFollowingRefs(userId: String): Flow<List<FollowingRef>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/following"
        emitAll(
            db.collection("users").document(userId).collection("following")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FollowingRef::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeFollowersRefs(userId: String): Flow<List<FollowerRef>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "public_profiles/$userId/followers"
        emitAll(
            db.collection("public_profiles").document(userId).collection("followers")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FollowerRef::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeComments(postId: String): Flow<List<PostComment>> = flow {
        val uid = requireUserId()
        require(postId.isNotBlank()) { "postId must not be blank" }
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("postVisibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeActiveStories(): Flow<List<Story>> = flow {
        val uid = requireUserId()
        val path = "stories"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    val now = System.currentTimeMillis()
                    snapshot.toObjects(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.expiresAtMillis > now }
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeStoryViews(storyId: String): Flow<List<StoryView>> = flow {
        val uid = requireUserId()
        require(storyId.isNotBlank()) { "storyId must not be blank" }
        val path = "stories/$storyId/views"
        emitAll(
            db.collection("stories").document(storyId).collection("views")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StoryView::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.viewedAt?.seconds ?: 0L }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeUserChats(userId: String): Flow<List<ChatThread>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "chats"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastMessageAt?.toDate()?.time ?: 0L }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeChatMessages(chatId: String, currentUserId: String): Flow<List<ChatMessage>> = flow {
        require(chatId.isNotBlank() && currentUserId.isNotBlank()) { "chatId and userId must not be blank" }
        val path = "chats/$chatId/messages"
        emitAll(
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("participantIds", currentUserId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .wrapFirestoreErrors(OperationType.LIST, path, currentUserId)
        )
    }

    // --- MUTATIONS ---

    suspend fun saveUserProfile(
        handle: String,
        displayName: String,
        bio: String,
        avatarKey: String,
        interests: List<String>,
        isNewProfile: Boolean,
        avatarBase64: String? = null,
        clearCustomAvatar: Boolean = false
    ): Result<Unit> {
        val sanitizedHandle = handle.trim().lowercase().replace(Regex("[^a-z0-9_]"), "")
        val cleanDisplayName = displayName.trim()
        val cleanBio = bio.trim().take(160)
        val cleanInterests = interests.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(10)

        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(sanitizedHandle.length in 3..24) {
                "Handle must be 3–24 lowercase letters, numbers, or underscores."
            }
            require(cleanDisplayName.length in 1..40) {
                "Display name must be 1–40 characters."
            }
            if (avatarBase64 != null) {
                require(avatarBase64.length <= 120_000) {
                    "Selected profile photo is too large."
                }
            }
            path = "users/$uid"

            val userRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_profiles").document(uid)
            val userEmail = auth.currentUser?.email?.take(120)

            val batch = db.batch()
            if (isNewProfile) {
                val privatePayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "handle" to sanitizedHandle,
                    "displayName" to cleanDisplayName,
                    "bio" to cleanBio,
                    "avatarKey" to avatarKey,
                    "interests" to cleanInterests,
                    "postsCount" to 0L,
                    "totalLikesReceived" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!userEmail.isNullOrBlank()) {
                    privatePayload["email"] = userEmail
                }
                if (avatarBase64 != null) {
                    privatePayload["avatarBase64"] = avatarBase64
                }
                val publicPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "handle" to sanitizedHandle,
                    "displayName" to cleanDisplayName,
                    "bio" to cleanBio,
                    "avatarKey" to avatarKey,
                    "interests" to cleanInterests,
                    "postsCount" to 0L,
                    "followersCount" to 0L,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (avatarBase64 != null) {
                    publicPayload["avatarBase64"] = avatarBase64
                }
                batch.set(userRef, privatePayload)
                batch.set(publicRef, publicPayload)
            } else {
                val publicSnap = runCatching { publicRef.get().await() }.getOrNull()
                val updateFields = mutableMapOf<String, Any>(
                    "handle" to sanitizedHandle,
                    "displayName" to cleanDisplayName,
                    "bio" to cleanBio,
                    "avatarKey" to avatarKey,
                    "interests" to cleanInterests,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (avatarBase64 != null) {
                    updateFields["avatarBase64"] = avatarBase64
                } else if (clearCustomAvatar) {
                    updateFields["avatarBase64"] = FieldValue.delete()
                }
                batch.update(userRef, updateFields)
                if (publicSnap?.exists() == true) {
                    batch.update(publicRef, updateFields)
                } else {
                    val publicPayload = mutableMapOf<String, Any>(
                        "userId" to uid,
                        "handle" to sanitizedHandle,
                        "displayName" to cleanDisplayName,
                        "bio" to cleanBio,
                        "avatarKey" to avatarKey,
                        "interests" to cleanInterests,
                        "postsCount" to 0L,
                        "followersCount" to 0L,
                        "visibility" to "public",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (avatarBase64 != null) {
                        publicPayload["avatarBase64"] = avatarBase64
                    }
                    batch.set(publicRef, publicPayload)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNewProfile) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createPost(
        profile: UserProfile,
        caption: String,
        category: String,
        tags: List<String>,
        mediaType: MediaType,
        mediaKey: String?,
        imageBase64: String?,
        localVideoUri: String? = null,
        videoDurationMs: Long? = null,
        audioTrack: String?
    ): Result<Unit> {
        val cleanCaption = caption.trim()
        val cleanCategory = category.trim()
        val cleanTags = tags.map { it.trim().removePrefix("#") }.filter { it.isNotEmpty() }.distinct().take(8)
        var path = "posts"

        return try {
            val uid = requireUserId()
            require(cleanCaption.length in 1..300) { "Caption must be 1–300 characters." }
            require(cleanCategory.length in 1..40) { "Please select a category." }
            if (imageBase64 != null) {
                require(imageBase64.length <= 180_000) { "Selected image is too large." }
            }
            if (localVideoUri != null) {
                require(localVideoUri.length <= 500) { "Video URI exceeds max length." }
            }
            if (videoDurationMs != null) {
                require(videoDurationMs in 0..600_000) { "Video duration must be under 10 minutes." }
            }

            val postRef = db.collection("posts").document()
            path = postRef.path
            val userRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_profiles").document(uid)

            val payload = mapOf(
                "authorId" to uid,
                "authorHandle" to profile.handle,
                "authorDisplayName" to profile.displayName,
                "authorAvatarKey" to profile.avatarKey,
                "caption" to cleanCaption,
                "category" to cleanCategory,
                "tags" to cleanTags,
                "mediaType" to mediaType.wireValue,
                "mediaKey" to mediaKey,
                "imageBase64" to imageBase64,
                "localVideoUri" to localVideoUri,
                "videoDurationMs" to videoDurationMs,
                "audioTrack" to audioTrack?.take(80),
                "visibility" to "public",
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "viewsCount" to 1L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(postRef, payload)
            batch.update(userRef, mapOf("postsCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp()))
            batch.update(publicRef, mapOf("postsCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        var path = "posts/$postId"
        return try {
            val uid = requireUserId()
            require(postId.isNotBlank()) { "postId must not be blank" }
            val postRef = db.collection("posts").document(postId)
            path = postRef.path
            postRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(post: Post, currentlyLiked: Boolean): Result<Unit> {
        var path = "posts/${post.id}"
        return try {
            val uid = requireUserId()
            require(post.id.isNotBlank()) { "Post ID missing" }

            val postRef = db.collection("posts").document(post.id)
            val postLikeRef = postRef.collection("likes").document(uid)
            val userLikedRef = db.collection("users").document(uid).collection("liked_posts").document(post.id)
            path = postRef.path

            val batch = db.batch()
            if (!currentlyLiked) {
                batch.set(
                    postLikeRef,
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    userLikedRef,
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "category" to post.category,
                        "tags" to post.tags.take(8),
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
            } else {
                batch.delete(postLikeRef)
                batch.delete(userLikedRef)
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSave(postId: String, currentlySaved: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_posts/$postId"
        return try {
            val uid = requireUserId()
            require(postId.isNotBlank()) { "Post ID missing" }
            val savedRef = db.collection("users").document(uid).collection("saved_posts").document(postId)
            path = savedRef.path
            if (!currentlySaved) {
                savedRef.set(
                    mapOf(
                        "userId" to uid,
                        "postId" to postId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                savedRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(
        targetUserId: String,
        targetHandle: String,
        myHandle: String,
        currentlyFollowing: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/following/$targetUserId"
        return try {
            val uid = requireUserId()
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Cannot follow this account." }
            val cleanMyHandle = myHandle.trim().lowercase().replace(Regex("[^a-z0-9_]"), "")
                .take(24)
                .let { if (it.length >= 3) it else "creator_${uid.take(6).lowercase()}" }
            val cleanTargetHandle = targetHandle.trim().lowercase().replace(Regex("[^a-z0-9_]"), "")
                .take(24)
                .let { if (it.length >= 3) it else "creator_${targetUserId.take(6).lowercase()}" }

            val followingRef = db.collection("users").document(uid).collection("following").document(targetUserId)
            val targetProfileRef = db.collection("public_profiles").document(targetUserId)
            val targetFollowerRef = targetProfileRef.collection("followers").document(uid)
            path = followingRef.path

            val targetProfileSnap = runCatching { targetProfileRef.get().await() }.getOrNull()
            val targetExists = targetProfileSnap?.exists() == true
            val existingFollowersCount = targetProfileSnap?.getLong("followersCount")

            val batch = db.batch()
            if (!currentlyFollowing) {
                batch.set(
                    followingRef,
                    mapOf(
                        "userId" to uid,
                        "targetUserId" to targetUserId,
                        "targetHandle" to cleanTargetHandle,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    targetFollowerRef,
                    mapOf(
                        "userId" to targetUserId,
                        "followerUserId" to uid,
                        "followerHandle" to cleanMyHandle,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                if (targetExists) {
                    val nextFollowers = (existingFollowersCount ?: 0L).coerceAtLeast(0L) + 1L
                    batch.update(
                        targetProfileRef,
                        mapOf(
                            "followersCount" to nextFollowers,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                batch.delete(followingRef)
                batch.delete(targetFollowerRef)
                if (targetExists && existingFollowersCount != null && existingFollowersCount > 0L) {
                    batch.update(
                        targetProfileRef,
                        mapOf(
                            "followersCount" to (existingFollowersCount - 1L).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            try {
                batch.commit().await()
            } catch (batchError: Exception) {
                if (batchError is CancellationException) throw batchError
                // Fallback: ensure following + follower link still commits even if target's public_profiles doc failed validation
                val fallbackBatch = db.batch()
                if (!currentlyFollowing) {
                    fallbackBatch.set(
                        followingRef,
                        mapOf(
                            "userId" to uid,
                            "targetUserId" to targetUserId,
                            "targetHandle" to cleanTargetHandle,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    fallbackBatch.set(
                        targetFollowerRef,
                        mapOf(
                            "userId" to targetUserId,
                            "followerUserId" to uid,
                            "followerHandle" to cleanMyHandle,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    fallbackBatch.delete(followingRef)
                    fallbackBatch.delete(targetFollowerRef)
                }
                fallbackBatch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(post: Post, profile: UserProfile, text: String): Result<Unit> {
        val cleanText = text.trim()
        var path = "posts/${post.id}/comments"
        return try {
            val uid = requireUserId()
            require(cleanText.length in 1..250) { "Comment must be 1–250 characters." }

            val postRef = db.collection("posts").document(post.id)
            val commentRef = postRef.collection("comments").document()
            path = commentRef.path

            val commentPayload = mapOf(
                "postId" to post.id,
                "postVisibility" to post.visibility,
                "authorId" to uid,
                "authorHandle" to profile.handle,
                "authorAvatarKey" to profile.avatarKey,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(commentRef, commentPayload)
            batch.update(
                postRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishSharedLocation(
        profile: UserProfile,
        latitude: Double,
        longitude: Double,
        cityLabel: String?,
        statusMessage: String?,
        approximateOnly: Boolean
    ): Result<Unit> {
        var path = "creator_locations/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(latitude in -90.0..90.0 && longitude in -180.0..180.0) {
                "Invalid GPS coordinates."
            }
            path = "creator_locations/$uid"
            val cleanCity = cityLabel?.trim()?.take(80)?.ifEmpty { null }
            val cleanStatus = statusMessage?.trim()?.take(100)?.ifEmpty { null }

            val payload = mapOf(
                "userId" to uid,
                "handle" to profile.handle,
                "displayName" to profile.displayName,
                "avatarKey" to profile.avatarKey,
                "interests" to profile.interests.take(10),
                "latitude" to latitude,
                "longitude" to longitude,
                "cityLabel" to cleanCity,
                "statusMessage" to cleanStatus,
                "approximateOnly" to approximateOnly,
                "sharingLocation" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            db.collection("creator_locations").document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun stopSharingLocation(): Result<Unit> {
        var path = "creator_locations/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "creator_locations/$uid"
            db.collection("creator_locations").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterPosts(profile: UserProfile): Result<Unit> {
        var path = "posts"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_profiles").document(uid)

            val starterSpecs = listOf(
                StarterPostSpec(
                    caption = "Rain-soaked neon reflections after midnight. Shot handheld on 35mm f/1.4.",
                    category = "Photography",
                    tags = listOf("Neon", "Street", "Cyberpunk"),
                    mediaType = MediaType.REEL,
                    mediaKey = StudioMediaPreset.NEON_CITY.key,
                    audioTrack = StudioMediaPreset.NEON_CITY.defaultAudio,
                    likes = 148L,
                    comments = 19L,
                    views = 2840L
                ),
                StarterPostSpec(
                    caption = "Late sunset analog beat tape session — layering warm Rhodes chords over crisp drums.",
                    category = "Music",
                    tags = listOf("LoFi", "Synth", "Vinyl"),
                    mediaType = MediaType.REEL,
                    mediaKey = StudioMediaPreset.VINYL_STUDIO.key,
                    audioTrack = StudioMediaPreset.VINYL_STUDIO.defaultAudio,
                    likes = 94L,
                    comments = 12L,
                    views = 1650L
                ),
                StarterPostSpec(
                    caption = "Above the cloud inversion at 3,200m. Worth every 4 AM alarm.",
                    category = "Travel",
                    tags = listOf("Alps", "Sunrise", "Hiking"),
                    mediaType = MediaType.PHOTO,
                    mediaKey = StudioMediaPreset.ALPINE_RIDGE.key,
                    audioTrack = StudioMediaPreset.ALPINE_RIDGE.defaultAudio,
                    likes = 230L,
                    comments = 31L,
                    views = 4120L
                ),
                StarterPostSpec(
                    caption = "Dirty iced matcha espresso pour in slow motion — morning ritual unlocked.",
                    category = "Food",
                    tags = listOf("Matcha", "Coffee", "Minimal"),
                    mediaType = MediaType.REEL,
                    mediaKey = StudioMediaPreset.ESPRESSO_ART.key,
                    audioTrack = StudioMediaPreset.ESPRESSO_ART.defaultAudio,
                    likes = 67L,
                    comments = 8L,
                    views = 980L
                )
            )

            val batch = db.batch()
            starterSpecs.forEach { spec ->
                val ref = db.collection("posts").document()
                val payload = mapOf<String, Any>(
                    "authorId" to uid,
                    "authorHandle" to profile.handle,
                    "authorDisplayName" to profile.displayName,
                    "authorAvatarKey" to (profile.avatarKey ?: "avatar_coral"),
                    "caption" to spec.caption,
                    "category" to spec.category,
                    "tags" to spec.tags,
                    "mediaType" to spec.mediaType.wireValue,
                    "mediaKey" to spec.mediaKey,
                    "audioTrack" to spec.audioTrack,
                    "visibility" to "public",
                    "likesCount" to spec.likes,
                    "commentsCount" to spec.comments,
                    "viewsCount" to spec.views,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(ref, payload)
            }
            batch.update(
                userRef,
                mapOf(
                    "postsCount" to FieldValue.increment(starterSpecs.size.toLong()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                publicRef,
                mapOf(
                    "postsCount" to FieldValue.increment(starterSpecs.size.toLong()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createStory(
        profile: UserProfile,
        mediaType: StoryMediaType,
        caption: String,
        imageBase64: String?,
        backgroundStyle: StoryBackgroundStyle
    ): Result<Unit> {
        val cleanCaption = caption.trim().take(220)
        var path = "stories"
        return try {
            val uid = requireUserId()
            if (mediaType == StoryMediaType.TEXT) {
                require(cleanCaption.isNotEmpty()) { "Write something for your story." }
            } else {
                require(!imageBase64.isNullOrBlank()) { "Please select a photo for your story." }
            }
            if (imageBase64 != null) {
                require(imageBase64.length <= 180_000) { "Selected story photo is too large." }
            }
            val storyRef = db.collection("stories").document()
            path = storyRef.path
            val expiresAt = System.currentTimeMillis() + 24L * 60L * 60L * 1000L

            val payload = mapOf(
                "authorId" to uid,
                "authorHandle" to profile.handle,
                "authorDisplayName" to profile.displayName,
                "authorAvatarKey" to profile.avatarKey,
                "authorAvatarBase64" to profile.avatarBase64?.takeIf { it.length <= 120_000 },
                "mediaType" to mediaType.wireValue,
                "caption" to cleanCaption,
                "imageBase64" to imageBase64,
                "backgroundStyle" to backgroundStyle.key,
                "visibility" to "public",
                "expiresAtMillis" to expiresAt,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            storyRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStory(storyId: String): Result<Unit> {
        var path = "stories/$storyId"
        return try {
            requireUserId()
            require(storyId.isNotBlank()) { "storyId missing" }
            val ref = db.collection("stories").document(storyId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markStoryViewed(storyId: String, viewerHandle: String): Result<Unit> {
        var path = "stories/$storyId/views"
        return try {
            val uid = requireUserId()
            if (storyId.isBlank()) return Result.success(Unit)
            val cleanHandle = viewerHandle.ifBlank { "creator_${uid.take(6).lowercase()}" }
            val viewRef = db.collection("stories").document(storyId).collection("views").document(uid)
            path = viewRef.path
            viewRef.set(
                mapOf(
                    "storyId" to storyId,
                    "viewerId" to uid,
                    "viewerHandle" to cleanHandle,
                    "viewedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendChatMessage(
        myProfile: UserProfile,
        peer: PublicProfile,
        text: String,
        imageBase64: String? = null,
        storyId: String? = null,
        storyPreviewCaption: String? = null
    ): Result<Unit> {
        val cleanText = text.trim().take(1000)
        var path = "chats"
        return try {
            val uid = requireUserId()
            require(peer.userId.isNotBlank() && peer.userId != uid) { "Cannot message this account." }
            require(cleanText.isNotEmpty() || !imageBase64.isNullOrBlank()) { "Type a message or pick a photo." }
            if (imageBase64 != null) {
                require(imageBase64.length <= 180_000) { "Selected photo is too large." }
            }

            val participants = ChatUtils.sortedParticipantIds(uid, peer.userId)
            val chatId = ChatUtils.buildChatId(uid, peer.userId)
            val chatRef = db.collection("chats").document(chatId)
            val msgRef = chatRef.collection("messages").document()
            path = msgRef.path

            val existingThread = runCatching { chatRef.get().await() }.getOrNull()
            val aIsMe = participants[0] == uid
            val summaryText = when {
                cleanText.isNotEmpty() -> cleanText.take(500)
                else -> "Sent a photo"
            }

            val msgText = if (cleanText.isNotEmpty()) cleanText else "Photo"
            val msgPayload = mapOf(
                "chatId" to chatId,
                "participantIds" to participants,
                "senderId" to uid,
                "senderHandle" to myProfile.handle,
                "text" to msgText,
                "imageBase64" to imageBase64,
                "storyId" to storyId,
                "storyPreviewCaption" to storyPreviewCaption?.take(120),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            if (existingThread?.exists() == true) {
                val updateFields = mutableMapOf<String, Any>(
                    "lastMessageText" to summaryText,
                    "lastMessageSenderId" to uid,
                    "lastMessageAt" to FieldValue.serverTimestamp()
                )
                if (!storyId.isNullOrBlank()) {
                    updateFields["lastMessageStoryId"] = storyId
                } else {
                    updateFields["lastMessageStoryId"] = FieldValue.delete()
                }
                batch.update(chatRef, updateFields)
            } else {
                val aId = participants[0]
                val bId = participants[1]
                val threadPayload = mapOf(
                    "participantIds" to participants,
                    "participantAId" to aId,
                    "participantAHandle" to if (aIsMe) myProfile.handle else peer.handle,
                    "participantADisplayName" to if (aIsMe) myProfile.displayName else peer.displayName,
                    "participantAAvatarKey" to if (aIsMe) myProfile.avatarKey else peer.avatarKey,
                    "participantBId" to bId,
                    "participantBHandle" to if (aIsMe) peer.handle else myProfile.handle,
                    "participantBDisplayName" to if (aIsMe) peer.displayName else myProfile.displayName,
                    "participantBAvatarKey" to if (aIsMe) peer.avatarKey else myProfile.avatarKey,
                    "lastMessageText" to summaryText,
                    "lastMessageSenderId" to uid,
                    "lastMessageStoryId" to storyId,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.set(chatRef, threadPayload)
            }
            batch.set(msgRef, msgPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChatMessage(chatId: String, messageId: String): Result<Unit> {
        var path = "chats/$chatId/messages/$messageId"
        return try {
            requireUserId()
            require(chatId.isNotBlank() && messageId.isNotBlank()) { "Invalid message reference" }
            val ref = db.collection("chats").document(chatId).collection("messages").document(messageId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private data class StarterPostSpec(
        val caption: String,
        val category: String,
        val tags: List<String>,
        val mediaType: MediaType,
        val mediaKey: String,
        val audioTrack: String,
        val likes: Long,
        val comments: Long,
        val views: Long
    )
}
