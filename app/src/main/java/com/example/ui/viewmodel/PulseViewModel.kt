package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.ChatUtils
import com.example.data.model.ComputedRoute
import com.example.data.model.CreatorLocation
import com.example.data.model.CreatorStoryTray
import com.example.data.model.FeedMode
import com.example.data.model.FollowerRef
import com.example.data.model.FollowingRef
import com.example.data.model.LikedPostRef
import com.example.data.model.MediaType
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.model.PublicProfile
import com.example.data.model.RankedPost
import com.example.data.model.RouteTravelMode
import com.example.data.model.SavedPostRef
import com.example.data.model.Story
import com.example.data.model.StoryBackgroundStyle
import com.example.data.model.StoryMediaType
import com.example.data.model.StoryView
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.PulseRepository
import com.example.domain.FeedRankingEngine
import com.example.domain.StoryTrayBuilder
import com.example.location.LocationHelper
import com.example.location.RoutesApiClient
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class PulseViewModel(
    private val repository: PulseRepository,
    val currentUserId: String
) : ViewModel() {

    private val _feedMode = MutableStateFlow(FeedMode.FOR_YOU)
    val feedMode: StateFlow<FeedMode> = _feedMode.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow<String?>(null)
    val selectedCategoryFilter: StateFlow<String?> = _selectedCategoryFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeCommentsPostId = MutableStateFlow<String?>(null)
    val activeCommentsPostId: StateFlow<String?> = _activeCommentsPostId.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _myDeviceLatLng = MutableStateFlow<LatLng?>(null)
    val myDeviceLatLng: StateFlow<LatLng?> = _myDeviceLatLng.asStateFlow()

    private val _selectedMapCreatorId = MutableStateFlow<String?>(null)
    val selectedMapCreatorId: StateFlow<String?> = _selectedMapCreatorId.asStateFlow()

    private val _selectedTravelMode = MutableStateFlow(RouteTravelMode.WALK)
    val selectedTravelMode: StateFlow<RouteTravelMode> = _selectedTravelMode.asStateFlow()

    private val _activeRouteState = MutableStateFlow<UiState<ComputedRoute>?>(null)
    val activeRouteState: StateFlow<UiState<ComputedRoute>?> = _activeRouteState.asStateFlow()

    private val _pendingFollowIds = MutableStateFlow<Set<String>>(emptySet())
    val pendingFollowIds: StateFlow<Set<String>> = _pendingFollowIds.asStateFlow()

    private val _optimisticFollowOverrides = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    private val _followError = MutableStateFlow<String?>(null)
    val followError: StateFlow<String?> = _followError.asStateFlow()

    private val _activeChatPeer = MutableStateFlow<PublicProfile?>(null)
    val activeChatPeer: StateFlow<PublicProfile?> = _activeChatPeer.asStateFlow()

    private val _viewedStoryIds = MutableStateFlow<Set<String>>(emptySet())
    val viewedStoryIds: StateFlow<Set<String>> = _viewedStoryIds.asStateFlow()

    private val _activeStoryIdForViews = MutableStateFlow<String?>(null)
    val activeStoryIdForViews: StateFlow<String?> = _activeStoryIdForViews.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    private fun <T> Flow<T>.toUiStateFlow(
        tag: String,
        fallbackMsg: String
    ): StateFlow<UiState<T>> = map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(tag, fallbackMsg, root)
            emit(UiState.Error(root.localizedMessage ?: fallbackMsg))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiStateFlow(TAG, "Failed to load profile")

    private val rawPostsState: StateFlow<UiState<List<Post>>> =
        repository.observePublicPosts()
            .toUiStateFlow(TAG, "Failed to load feed")

    val likedRefsState: StateFlow<List<LikedPostRef>> =
        repository.observeLikedPostRefs(currentUserId)
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
                ) throw error
                Log.w(TAG, "Error observing liked refs", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val savedRefsState: StateFlow<List<SavedPostRef>> =
        repository.observeSavedPostRefs(currentUserId)
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
                ) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val followingRefsState: StateFlow<List<FollowingRef>> =
        repository.observeFollowingRefs(currentUserId)
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
                ) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val effectiveFollowingIds: StateFlow<Set<String>> = combine(
        followingRefsState,
        _optimisticFollowOverrides
    ) { refs, overrides ->
        val ids = refs.mapNotNull { ref ->
            ref.targetUserId.ifBlank { ref.id }.takeIf { it.isNotBlank() }
        }.toMutableSet()
        overrides.forEach { (uid, shouldFollow) ->
            if (shouldFollow) ids.add(uid) else ids.remove(uid)
        }
        ids.toSet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val followersRefsState: StateFlow<List<FollowerRef>> =
        repository.observeFollowersRefs(currentUserId)
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
                ) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val publicProfilesState: StateFlow<List<PublicProfile>> =
        repository.observeAllPublicProfiles()
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
                ) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val sharedCreatorLocationsState: StateFlow<List<CreatorLocation>> =
        repository.observeSharedCreatorLocations()
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
                ) throw error
                Log.w(TAG, "Error observing creator locations", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val mySharedLocationState: StateFlow<CreatorLocation?> =
        repository.observeMySharedLocation(currentUserId)
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
                ) throw error
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val rankedFeedState: StateFlow<UiState<List<RankedPost>>> = combine(
        rawPostsState,
        userProfileState,
        likedRefsState,
        savedRefsState,
        effectiveFollowingIds,
        _feedMode
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val postsUi = values[0] as UiState<List<Post>>
        @Suppress("UNCHECKED_CAST")
        val profileUi = values[1] as UiState<UserProfile?>
        @Suppress("UNCHECKED_CAST")
        val likedRefs = values[2] as List<LikedPostRef>
        @Suppress("UNCHECKED_CAST")
        val savedRefs = values[3] as List<SavedPostRef>
        @Suppress("UNCHECKED_CAST")
        val followingIds = values[4] as Set<String>
        val mode = values[5] as FeedMode

        when (postsUi) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> UiState.Error(postsUi.message)
            is UiState.Success -> {
                val interests = (profileUi as? UiState.Success)?.data?.interests.orEmpty()
                val savedIds = savedRefs.map { it.postId }.toSet()
                val ranked = FeedRankingEngine.rankPosts(
                    posts = postsUi.data,
                    userInterests = interests,
                    likedRefs = likedRefs,
                    savedPostIds = savedIds,
                    followingIds = followingIds,
                    mode = mode
                )
                UiState.Success(ranked)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    val allRankedPostsState: StateFlow<List<RankedPost>> = combine(
        rawPostsState,
        userProfileState,
        likedRefsState,
        savedRefsState,
        effectiveFollowingIds
    ) { postsUi, profileUi, likedRefs, savedRefs, followingIds ->
        val posts = (postsUi as? UiState.Success)?.data.orEmpty()
        val interests = (profileUi as? UiState.Success)?.data?.interests.orEmpty()
        FeedRankingEngine.rankPosts(
            posts = posts,
            userInterests = interests,
            likedRefs = likedRefs,
            savedPostIds = savedRefs.map { it.postId }.toSet(),
            followingIds = followingIds,
            mode = FeedMode.FOR_YOU
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val exploreRankedPosts: StateFlow<List<RankedPost>> = combine(
        allRankedPostsState,
        _selectedCategoryFilter,
        _searchQuery
    ) { allRanked, categoryFilter, query ->
        FeedRankingEngine.filterExplorePosts(
            rankedPosts = allRanked,
            categoryFilter = categoryFilter,
            searchQuery = query
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val activeCommentsState: StateFlow<UiState<List<PostComment>>> =
        _activeCommentsPostId.flatMapLatest { postId ->
            if (postId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeComments(postId)
                    .map<List<PostComment>, UiState<List<PostComment>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Unable to load comments"))
                    }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val activeStoriesState: StateFlow<List<Story>> =
        repository.observeActiveStories()
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
                ) throw error
                Log.w(TAG, "Error observing active stories", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val storyTraysState: StateFlow<List<CreatorStoryTray>> = combine(
        activeStoriesState,
        userProfileState,
        publicProfilesState,
        _viewedStoryIds
    ) { stories, profileUi, publicProfiles, viewedIds ->
        val myProfile = (profileUi as? UiState.Success)?.data
        StoryTrayBuilder.buildTrays(
            stories = stories,
            currentUserId = currentUserId,
            myProfile = myProfile,
            publicProfiles = publicProfiles,
            viewedStoryIds = viewedIds
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val chatThreadsState: StateFlow<List<ChatThread>> =
        repository.observeUserChats(currentUserId)
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
                ) throw error
                Log.w(TAG, "Error observing chat threads", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val activeChatMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _activeChatPeer.flatMapLatest { peer ->
            if (peer == null || peer.userId.isBlank() || peer.userId == currentUserId) {
                flowOf(UiState.Success(emptyList()))
            } else {
                val chatId = ChatUtils.buildChatId(currentUserId, peer.userId)
                repository.observeChatMessages(chatId, currentUserId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Unable to load messages"))
                    }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val activeStoryViewsState: StateFlow<List<StoryView>> =
        _activeStoryIdForViews.flatMapLatest { storyId ->
            if (storyId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeStoryViews(storyId)
                    .catch { error ->
                        if (error is CancellationException &&
                            generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
                        ) throw error
                        emit(emptyList())
                    }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    fun setFeedMode(mode: FeedMode) {
        _feedMode.value = mode
    }

    fun setCategoryFilter(category: String?) {
        _selectedCategoryFilter.value = if (_selectedCategoryFilter.value == category) null else category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openComments(postId: String) {
        _activeCommentsPostId.value = postId
    }

    fun closeComments() {
        _activeCommentsPostId.value = null
    }

    fun saveUserProfile(
        handle: String,
        displayName: String,
        bio: String,
        avatarKey: String,
        interests: List<String>,
        isNewProfile: Boolean,
        avatarBase64: String? = null,
        clearCustomAvatar: Boolean = false,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveUserProfile(
                handle = handle,
                displayName = displayName,
                bio = bio,
                avatarKey = avatarKey,
                interests = interests,
                isNewProfile = isNewProfile,
                avatarBase64 = avatarBase64,
                clearCustomAvatar = clearCustomAvatar
            )
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _events.tryEmit(if (isNewProfile) "Welcome to Bluetip!" else "Profile updated")
                    onComplete()
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not save profile")
                }
            )
        }
    }

    fun createPost(
        caption: String,
        category: String,
        tags: List<String>,
        mediaType: MediaType,
        mediaKey: String?,
        imageBase64: String?,
        localVideoUri: String? = null,
        videoDurationMs: Long? = null,
        audioTrack: String?,
        onSuccess: () -> Unit
    ) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        if (profile == null) {
            _events.tryEmit("Please finish your profile setup first.")
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createPost(
                profile = profile,
                caption = caption,
                category = category,
                tags = tags,
                mediaType = mediaType,
                mediaKey = mediaKey,
                imageBase64 = imageBase64,
                localVideoUri = localVideoUri,
                videoDurationMs = videoDurationMs,
                audioTrack = audioTrack
            )
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _events.tryEmit("Published to Bluetip!")
                    onSuccess()
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to publish post")
                }
            )
        }
    }

    fun toggleLike(rankedPost: RankedPost) {
        viewModelScope.launch {
            val result = repository.toggleLike(rankedPost.post, rankedPost.likedByMe)
            result.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Could not update like")
            }
        }
    }

    fun toggleSave(rankedPost: RankedPost) {
        viewModelScope.launch {
            val result = repository.toggleSave(rankedPost.post.id, rankedPost.savedByMe)
            result.fold(
                onSuccess = {
                    _events.tryEmit(if (!rankedPost.savedByMe) "Saved to collection" else "Removed from saved")
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not update bookmark")
                }
            )
        }
    }

    fun clearFollowError() {
        _followError.value = null
    }

    fun toggleFollow(targetUserId: String, targetHandle: String, currentlyFollowing: Boolean) {
        if (targetUserId.isBlank() || targetUserId == currentUserId || targetUserId in _pendingFollowIds.value) {
            return
        }
        val myHandle = (userProfileState.value as? UiState.Success)?.data?.handle
            ?.takeIf { it.length >= 3 }
            ?: "creator_${currentUserId.take(6).lowercase()}"
        val desiredFollowing = !currentlyFollowing
        _followError.value = null
        _pendingFollowIds.value = _pendingFollowIds.value + targetUserId
        _optimisticFollowOverrides.value = _optimisticFollowOverrides.value + (targetUserId to desiredFollowing)

        viewModelScope.launch {
            val result = repository.toggleFollow(targetUserId, targetHandle, myHandle, currentlyFollowing)
            _pendingFollowIds.value = _pendingFollowIds.value - targetUserId
            result.fold(
                onSuccess = {
                    val synced = followingRefsState.value.any {
                        it.targetUserId.ifBlank { it.id } == targetUserId
                    }
                    if (synced == desiredFollowing) {
                        _optimisticFollowOverrides.value = _optimisticFollowOverrides.value - targetUserId
                    }
                },
                onFailure = { err ->
                    _optimisticFollowOverrides.value = _optimisticFollowOverrides.value - targetUserId
                    val msg = err.localizedMessage ?: "Could not update follow status"
                    _followError.value = msg
                    _events.tryEmit(msg)
                }
            )
        }
    }

    fun addComment(post: Post, text: String, onSuccess: () -> Unit = {}) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        if (profile == null) {
            _events.tryEmit("Complete your profile to comment.")
            return
        }
        viewModelScope.launch {
            val result = repository.addComment(post, profile, text)
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to send comment")
                }
            )
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            val result = repository.deletePost(postId)
            result.fold(
                onSuccess = { _events.tryEmit("Post deleted") },
                onFailure = { err -> _events.tryEmit(err.localizedMessage ?: "Could not delete post") }
            )
        }
    }

    fun seedStarterPosts() {
        val profile = (userProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.seedStarterPosts(profile)
            _isMutating.value = false
            result.fold(
                onSuccess = { _events.tryEmit("Starter community reels added!") },
                onFailure = { err -> _events.tryEmit(err.localizedMessage ?: "Could not load starter posts") }
            )
        }
    }

    fun setDeviceLatLng(latLng: LatLng?) {
        _myDeviceLatLng.value = latLng
    }

    fun selectCreatorOnMap(userId: String?) {
        _selectedMapCreatorId.value = userId
        if (userId == null) {
            _activeRouteState.value = null
        }
    }

    fun setRouteTravelMode(mode: RouteTravelMode) {
        _selectedTravelMode.value = mode
    }

    fun clearActiveRoute() {
        _activeRouteState.value = null
    }

    fun shareMyLocation(
        rawLatLng: LatLng,
        cityLabel: String?,
        statusMessage: String?,
        approximateOnly: Boolean
    ) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        if (profile == null) {
            _events.tryEmit("Complete your profile before sharing your location.")
            return
        }
        val (lat, lng) = if (approximateOnly) {
            LocationHelper.roundApproximate(rawLatLng.latitude, rawLatLng.longitude)
        } else {
            rawLatLng.latitude to rawLatLng.longitude
        }
        _myDeviceLatLng.value = rawLatLng
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.publishSharedLocation(
                profile = profile,
                latitude = lat,
                longitude = lng,
                cityLabel = cityLabel,
                statusMessage = statusMessage,
                approximateOnly = approximateOnly
            )
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _events.tryEmit(
                        if (approximateOnly) "Sharing approximate neighborhood pin"
                        else "Live pin shared with Bluetip creators"
                    )
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to share location")
                }
            )
        }
    }

    fun stopSharingLocation() {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.stopSharingLocation()
            _isMutating.value = false
            result.fold(
                onSuccess = { _events.tryEmit("Location sharing paused") },
                onFailure = { err -> _events.tryEmit(err.localizedMessage ?: "Could not stop location sharing") }
            )
        }
    }

    fun computeRouteToCreator(
        creator: CreatorLocation,
        travelMode: RouteTravelMode = _selectedTravelMode.value
    ) {
        val origin = _myDeviceLatLng.value ?: mySharedLocationState.value?.let {
            LatLng(it.latitude, it.longitude)
        }
        if (origin == null) {
            _activeRouteState.value = UiState.Error("Enable location access or share your pin to calculate a route.")
            return
        }
        _selectedMapCreatorId.value = creator.userId
        _selectedTravelMode.value = travelMode
        _activeRouteState.value = UiState.Loading

        viewModelScope.launch {
            val result = RoutesApiClient.computeRoute(
                origin = origin,
                destinationUserId = creator.userId,
                destinationHandle = creator.handle,
                destination = LatLng(creator.latitude, creator.longitude),
                travelMode = travelMode
            )
            _activeRouteState.value = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { err ->
                    UiState.Error(err.localizedMessage ?: "Unable to calculate route.")
                }
            )
        }
    }

    fun openChatWithCreator(peer: PublicProfile) {
        if (peer.userId.isBlank() || peer.userId == currentUserId) return
        val enriched = publicProfilesState.value.firstOrNull { it.userId == peer.userId } ?: peer
        _activeChatPeer.value = enriched
    }

    fun openChatWithThread(thread: ChatThread) {
        val resolved = ChatUtils.resolvePeer(thread, currentUserId)
        if (resolved.userId.isBlank() || resolved.userId == currentUserId) return
        val enriched = publicProfilesState.value.firstOrNull { it.userId == resolved.userId } ?: resolved
        _activeChatPeer.value = enriched
    }

    fun closeActiveChat() {
        _activeChatPeer.value = null
    }

    fun publishStory(
        mediaType: StoryMediaType,
        caption: String,
        imageBase64: String?,
        backgroundStyle: StoryBackgroundStyle,
        onSuccess: () -> Unit = {}
    ) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        if (profile == null) {
            _events.tryEmit("Please finish your profile setup first.")
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createStory(
                profile = profile,
                mediaType = mediaType,
                caption = caption,
                imageBase64 = imageBase64,
                backgroundStyle = backgroundStyle
            )
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _events.tryEmit("Story shared for 24h!")
                    onSuccess()
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to post story")
                }
            )
        }
    }

    fun deleteStory(storyId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteStory(storyId)
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _events.tryEmit("Story deleted")
                    onSuccess()
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not delete story")
                }
            )
        }
    }

    fun markStoryViewed(story: Story) {
        if (story.id.isBlank()) return
        _viewedStoryIds.value = _viewedStoryIds.value + story.id
        if (story.authorId == currentUserId) return
        val myHandle = (userProfileState.value as? UiState.Success)?.data?.handle
            ?: "creator_${currentUserId.take(6).lowercase()}"
        viewModelScope.launch {
            repository.markStoryViewed(story.id, myHandle)
        }
    }

    fun openStoryViews(storyId: String?) {
        _activeStoryIdForViews.value = storyId
    }

    fun sendChatMessage(
        text: String,
        imageBase64: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val peer = _activeChatPeer.value
        if (profile == null || peer == null) {
            _events.tryEmit("Select a creator to message.")
            return
        }
        viewModelScope.launch {
            val result = repository.sendChatMessage(
                myProfile = profile,
                peer = peer,
                text = text,
                imageBase64 = imageBase64
            )
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to send message")
                }
            )
        }
    }

    fun replyToStory(
        story: Story,
        text: String,
        onSuccess: () -> Unit = {}
    ) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        if (profile == null) {
            _events.tryEmit("Complete your profile to reply.")
            return
        }
        if (story.authorId.isBlank() || story.authorId == currentUserId) return
        val peer = publicProfilesState.value.firstOrNull { it.userId == story.authorId }
            ?: PublicProfile(
                userId = story.authorId,
                handle = story.authorHandle,
                displayName = story.authorDisplayName.ifBlank { "@${story.authorHandle}" },
                avatarKey = story.authorAvatarKey,
                avatarBase64 = story.authorAvatarBase64
            )
        val preview = story.caption.ifBlank {
            if (story.mediaType == StoryMediaType.PHOTO.wireValue) "Photo story" else "Story"
        }
        viewModelScope.launch {
            val result = repository.sendChatMessage(
                myProfile = profile,
                peer = peer,
                text = text,
                storyId = story.id,
                storyPreviewCaption = preview
            )
            result.fold(
                onSuccess = {
                    _events.tryEmit("Reply sent to @${peer.handle}")
                    onSuccess()
                },
                onFailure = { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not reply to story")
                }
            )
        }
    }

    fun deleteChatMessage(chatId: String, messageId: String) {
        viewModelScope.launch {
            val result = repository.deleteChatMessage(chatId, messageId)
            result.fold(
                onSuccess = { _events.tryEmit("Message removed") },
                onFailure = { err -> _events.tryEmit(err.localizedMessage ?: "Could not delete message") }
            )
        }
    }

    private companion object {
        const val TAG = "PulseVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
