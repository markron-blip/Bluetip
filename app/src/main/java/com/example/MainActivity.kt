package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.model.PublicProfile
import com.example.data.model.RankedPost
import com.example.data.model.UiState
import com.example.data.repository.PulseRepository
import com.example.domain.AnalyticsTimeframe
import com.example.domain.CreatorAnalyticsEngine
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CommentsBottomSheet
import com.example.ui.screens.ConnectionsSheet
import com.example.ui.screens.CreatePostScreen
import com.example.ui.screens.CreatorAnalyticsScreen
import com.example.ui.screens.CreatorProfileSheet
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.OnboardingProfileScreen
import com.example.ui.screens.PostDetailOverlay
import com.example.ui.screens.ProfileConnectionTab
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StoryComposerSheet
import com.example.ui.screens.StoryViewerOverlay
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.PulseReelTheme
import com.example.ui.viewmodel.PulseViewModel
import com.example.util.ImageHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_FEED = "feed"
const val ROUTE_EXPLORE = "explore"
const val ROUTE_CREATE = "create"
const val ROUTE_MAP = "map"
const val ROUTE_PROFILE = "profile"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_ANALYTICS = "analytics"
const val ROUTE_CHAT = "chat"

private const val PREFS_NAME = "bluetip_prefs"
private const val KEY_AUTO_PLAY = "auto_play_reels"
private const val KEY_DATA_SAVER = "data_saver"

private data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PulseReelTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener updates currentUser reactively */ })
    } else {
        key(user.uid) {
            AuthenticatedPulseShell(
                currentUserId = user.uid,
                suggestedName = user.displayName.orEmpty(),
                suggestedEmail = user.email
            )
        }
    }
}

@Composable
private fun AuthenticatedPulseShell(
    currentUserId: String,
    suggestedName: String,
    suggestedEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val prefs = remember(context) { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    val viewModel: PulseViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PulseViewModel(PulseRepository(db), currentUserId)
            }
        }
    )

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val feedState by viewModel.rankedFeedState.collectAsStateWithLifecycle()
    val feedMode by viewModel.feedMode.collectAsStateWithLifecycle()
    val allRankedPosts by viewModel.allRankedPostsState.collectAsStateWithLifecycle()
    val explorePosts by viewModel.exploreRankedPosts.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val publicProfiles by viewModel.publicProfilesState.collectAsStateWithLifecycle()
    val likedRefs by viewModel.likedRefsState.collectAsStateWithLifecycle()
    val savedRefs by viewModel.savedRefsState.collectAsStateWithLifecycle()
    val followingRefs by viewModel.followingRefsState.collectAsStateWithLifecycle()
    val effectiveFollowingIds by viewModel.effectiveFollowingIds.collectAsStateWithLifecycle()
    val pendingFollowIds by viewModel.pendingFollowIds.collectAsStateWithLifecycle()
    val followError by viewModel.followError.collectAsStateWithLifecycle()
    val followersRefs by viewModel.followersRefsState.collectAsStateWithLifecycle()
    val activeCommentsPostId by viewModel.activeCommentsPostId.collectAsStateWithLifecycle()
    val activeCommentsState by viewModel.activeCommentsState.collectAsStateWithLifecycle()
    val sharedCreatorLocations by viewModel.sharedCreatorLocationsState.collectAsStateWithLifecycle()
    val mySharedLocation by viewModel.mySharedLocationState.collectAsStateWithLifecycle()
    val myDeviceLatLng by viewModel.myDeviceLatLng.collectAsStateWithLifecycle()
    val selectedMapCreatorId by viewModel.selectedMapCreatorId.collectAsStateWithLifecycle()
    val selectedTravelMode by viewModel.selectedTravelMode.collectAsStateWithLifecycle()
    val activeRouteState by viewModel.activeRouteState.collectAsStateWithLifecycle()
    val storyTrays by viewModel.storyTraysState.collectAsStateWithLifecycle()
    val chatThreads by viewModel.chatThreadsState.collectAsStateWithLifecycle()
    val activeChatPeer by viewModel.activeChatPeer.collectAsStateWithLifecycle()
    val activeChatMessagesState by viewModel.activeChatMessagesState.collectAsStateWithLifecycle()
    val activeStoryViews by viewModel.activeStoryViewsState.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()

    var autoPlayReels by remember { mutableStateOf(prefs.getBoolean(KEY_AUTO_PLAY, true)) }
    var dataSaverEnabled by remember { mutableStateOf(prefs.getBoolean(KEY_DATA_SAVER, false)) }
    var cacheSizeBytes by remember { mutableLongStateOf(0L) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PulseCoral)
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(text = pState.message, color = MaterialTheme.colorScheme.error)
            }
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null) {
                OnboardingProfileScreen(
                    suggestedName = suggestedName,
                    suggestedEmail = suggestedEmail,
                    isSubmitting = isMutating,
                    onSubmitProfile = { handle, displayName, bio, avatarKey, interests ->
                        viewModel.saveUserProfile(
                            handle = handle,
                            displayName = displayName,
                            bio = bio,
                            avatarKey = avatarKey,
                            interests = interests,
                            isNewProfile = true
                        )
                    },
                    onSignOut = {
                        signOutUser(credentialManager, scope)
                    }
                )
            } else {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route ?: ROUTE_FEED

                var inspectedCreatorId by remember { mutableStateOf<String?>(null) }
                var detailPostId by remember { mutableStateOf<String?>(null) }
                var connectionsInitialTab by remember { mutableStateOf<ProfileConnectionTab?>(null) }
                var openEditProfileSignal by remember { mutableIntStateOf(0) }
                var showStoryComposer by remember { mutableStateOf(false) }
                var activeStoryAuthorId by remember { mutableStateOf<String?>(null) }

                val hasUnviewedStories = remember(storyTrays) {
                    storyTrays.any { !it.isOwnStory && it.hasUnviewed }
                }

                LaunchedEffect(currentRoute) {
                    if (currentRoute == ROUTE_SETTINGS) {
                        cacheSizeBytes = ImageHelper.computeCacheSizeBytes(context)
                    }
                }

                val likedIds = remember(likedRefs) { likedRefs.map { it.postId }.toSet() }
                val savedIds = remember(savedRefs) { savedRefs.map { it.postId }.toSet() }
                val followingIds = effectiveFollowingIds
                val avatarPhotoByUserId = remember(publicProfiles, profile, currentUserId) {
                    buildMap {
                        publicProfiles.forEach { pub ->
                            if (!pub.avatarBase64.isNullOrBlank()) {
                                put(pub.userId, pub.avatarBase64)
                            }
                        }
                        if (!profile.avatarBase64.isNullOrBlank()) {
                            put(currentUserId, profile.avatarBase64)
                        }
                    }
                }
                val myPosts = remember(allRankedPosts, currentUserId) {
                    allRankedPosts.filter { it.post.authorId == currentUserId }
                }
                val likedPosts = remember(allRankedPosts, likedIds) {
                    allRankedPosts.filter { it.post.id in likedIds }
                }
                val savedPosts = remember(allRankedPosts, savedIds) {
                    allRankedPosts.filter { it.post.id in savedIds }
                }
                val myPublicProfile = remember(publicProfiles, currentUserId) {
                    publicProfiles.firstOrNull { it.userId == currentUserId }
                }
                val displayedFollowersCount = maxOf(
                    myPublicProfile?.followersCount ?: 0L,
                    followersRefs.size.toLong()
                )

                val tabs = remember {
                    listOf(
                        NavTabItem(ROUTE_FEED, "Feed", Icons.Filled.Home, Icons.Outlined.Home, "nav_feed"),
                        NavTabItem(ROUTE_EXPLORE, "Explore", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_explore"),
                        NavTabItem(ROUTE_CREATE, "Create", Icons.Filled.AddBox, Icons.Outlined.AddBox, "nav_create"),
                        NavTabItem(ROUTE_MAP, "Map", Icons.Filled.Map, Icons.Outlined.Map, "nav_map"),
                        NavTabItem(ROUTE_PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
                    )
                }

                val showNavChrome = currentRoute in setOf(
                    ROUTE_FEED,
                    ROUTE_EXPLORE,
                    ROUTE_CREATE,
                    ROUTE_MAP,
                    ROUTE_PROFILE
                )

                val navigateToTab: (String) -> Unit = { route ->
                    navController.navigate(route) {
                        popUpTo(ROUTE_FEED) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                val openChatRoute: (PublicProfile?) -> Unit = { peer ->
                    if (peer != null) {
                        viewModel.openChatWithCreator(peer)
                    } else {
                        viewModel.closeActiveChat()
                    }
                    if (currentRoute != ROUTE_CHAT) {
                        navController.navigate(ROUTE_CHAT) {
                            launchSingleTop = true
                        }
                    }
                }

                if (showNavChrome && currentRoute != ROUTE_FEED) {
                    BackHandler { navigateToTab(ROUTE_FEED) }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavRail = maxWidth >= 600.dp

                    Scaffold(
                        containerColor = ObsidianBg,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            if (showNavChrome && !useNavRail) {
                                NavigationBar(
                                    containerColor = MidnightSurface,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    tabs.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateToTab(tab.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = PulseCoral,
                                                selectedTextColor = Color.White,
                                                indicatorColor = PulseCoral.copy(alpha = 0.16f),
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            modifier = Modifier.testTag(tab.testTag)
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
                            if (showNavChrome && useNavRail) {
                                NavigationRail(
                                    containerColor = MidnightSurface,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    tabs.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateToTab(tab.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = PulseCoral,
                                                selectedTextColor = Color.White,
                                                indicatorColor = PulseCoral.copy(alpha = 0.16f),
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }

                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_FEED,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            ) {
                                composable(ROUTE_FEED) {
                                    FeedScreen(
                                        feedState = feedState,
                                        feedMode = feedMode,
                                        currentUserId = currentUserId,
                                        isMutating = isMutating,
                                        onSelectFeedMode = viewModel::setFeedMode,
                                        onToggleLike = viewModel::toggleLike,
                                        onDoubleTapLike = { post ->
                                            if (!post.likedByMe) viewModel.toggleLike(post)
                                        },
                                        onToggleSave = viewModel::toggleSave,
                                        onOpenComments = viewModel::openComments,
                                        onOpenCreatorProfile = { authorId ->
                                            if (authorId == currentUserId) {
                                                navigateToTab(ROUTE_PROFILE)
                                            } else {
                                                inspectedCreatorId = authorId
                                            }
                                        },
                                        onToggleFollow = viewModel::toggleFollow,
                                        onDeletePost = viewModel::deletePost,
                                        onCreatePostClick = { navigateToTab(ROUTE_CREATE) },
                                        onSeedStarterPosts = viewModel::seedStarterPosts,
                                        onOpenChat = { openChatRoute(null) },
                                        hasUnviewedStories = hasUnviewedStories,
                                        avatarPhotoByUserId = avatarPhotoByUserId,
                                        autoPlayReels = autoPlayReels
                                    )
                                }

                                composable(ROUTE_EXPLORE) {
                                    ExploreScreen(
                                        rankedPosts = explorePosts,
                                        publicProfiles = publicProfiles,
                                        selectedCategory = selectedCategory,
                                        searchQuery = searchQuery,
                                        onSearchQueryChange = viewModel::setSearchQuery,
                                        onSelectCategory = viewModel::setCategoryFilter,
                                        onPostClick = { ranked -> detailPostId = ranked.post.id },
                                        onToggleLike = viewModel::toggleLike,
                                        onCreatorClick = { uid ->
                                            if (uid == currentUserId) navigateToTab(ROUTE_PROFILE)
                                            else inspectedCreatorId = uid
                                        },
                                        onOpenChat = { openChatRoute(null) },
                                        hasUnviewedStories = hasUnviewedStories
                                    )
                                }

                                composable(ROUTE_CREATE) {
                                    CreatePostScreen(
                                        isPublishing = isMutating,
                                        onPublishPost = { caption, category, tags, mediaType, mediaKey, imageBase64, localVideoUri, videoDurationMs, audio ->
                                            viewModel.createPost(
                                                caption = caption,
                                                category = category,
                                                tags = tags,
                                                mediaType = mediaType,
                                                mediaKey = mediaKey,
                                                imageBase64 = imageBase64,
                                                localVideoUri = localVideoUri,
                                                videoDurationMs = videoDurationMs,
                                                audioTrack = audio,
                                                onSuccess = { navigateToTab(ROUTE_FEED) }
                                            )
                                        }
                                    )
                                }

                                composable(ROUTE_MAP) {
                                    MapScreen(
                                        currentUserId = currentUserId,
                                        sharedCreators = sharedCreatorLocations,
                                        mySharedLocation = mySharedLocation,
                                        myDeviceLatLng = myDeviceLatLng,
                                        selectedCreatorId = selectedMapCreatorId,
                                        selectedTravelMode = selectedTravelMode,
                                        activeRouteState = activeRouteState,
                                        followingIds = followingIds,
                                        isMutating = isMutating,
                                        onDeviceLatLngUpdated = viewModel::setDeviceLatLng,
                                        onShareLocation = viewModel::shareMyLocation,
                                        onStopSharingLocation = viewModel::stopSharingLocation,
                                        onSelectCreator = viewModel::selectCreatorOnMap,
                                        onSelectTravelMode = viewModel::setRouteTravelMode,
                                        onComputeRoute = viewModel::computeRouteToCreator,
                                        onClearRoute = viewModel::clearActiveRoute,
                                        onOpenCreatorProfile = { uid ->
                                            if (uid == currentUserId) navigateToTab(ROUTE_PROFILE)
                                            else inspectedCreatorId = uid
                                        }
                                    )
                                }

                                composable(ROUTE_PROFILE) {
                                    ProfileScreen(
                                        profile = profile,
                                        myPosts = myPosts,
                                        likedPosts = likedPosts,
                                        savedPosts = savedPosts,
                                        followingCount = followingIds.size,
                                        followersCount = displayedFollowersCount,
                                        isMutating = isMutating,
                                        openEditSheetSignal = openEditProfileSignal,
                                        onUpdateProfile = { handle, displayName, bio, avatarKey, interests, avatarBase64, clearCustomAvatar ->
                                            viewModel.saveUserProfile(
                                                handle = handle,
                                                displayName = displayName,
                                                bio = bio,
                                                avatarKey = avatarKey,
                                                interests = interests,
                                                isNewProfile = false,
                                                avatarBase64 = avatarBase64,
                                                clearCustomAvatar = clearCustomAvatar
                                            )
                                        },
                                        onPostClick = { ranked -> detailPostId = ranked.post.id },
                                        onOpenConnections = { tab -> connectionsInitialTab = tab },
                                        onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                                        onOpenAnalytics = { navController.navigate(ROUTE_ANALYTICS) },
                                        onOpenChat = { openChatRoute(null) },
                                        hasUnviewedStories = hasUnviewedStories
                                    )
                                }

                                composable(ROUTE_SETTINGS) {
                                    val summary = remember(myPosts, displayedFollowersCount, followingIds.size) {
                                        CreatorAnalyticsEngine.compute(
                                            posts = myPosts.map { it.post },
                                            followersCount = displayedFollowersCount,
                                            followingCount = followingIds.size,
                                            timeframe = AnalyticsTimeframe.ALL_TIME
                                        )
                                    }
                                    SettingsScreen(
                                        profile = profile,
                                        analyticsSummary = summary,
                                        autoPlayReels = autoPlayReels,
                                        dataSaverEnabled = dataSaverEnabled,
                                        cacheSizeBytes = cacheSizeBytes,
                                        onToggleAutoPlay = { enabled ->
                                            autoPlayReels = enabled
                                            prefs.edit().putBoolean(KEY_AUTO_PLAY, enabled).apply()
                                        },
                                        onToggleDataSaver = { enabled ->
                                            dataSaverEnabled = enabled
                                            prefs.edit().putBoolean(KEY_DATA_SAVER, enabled).apply()
                                        },
                                        onClearCache = {
                                            scope.launch {
                                                val clearedBytes = ImageHelper.clearAppCache(context)
                                                cacheSizeBytes = ImageHelper.computeCacheSizeBytes(context)
                                                val clearedMb = clearedBytes / (1024.0 * 1024.0)
                                                snackbarHostState.showSnackbar(
                                                    if (clearedBytes > 0L) String.format("Cleared %.1f MB of cache", clearedMb.coerceAtLeast(0.1))
                                                    else "Cache is already clean"
                                                )
                                            }
                                        },
                                        onOpenAnalytics = { navController.navigate(ROUTE_ANALYTICS) },
                                        onOpenEditProfile = {
                                            openEditProfileSignal++
                                            navController.popBackStack()
                                        },
                                        onOpenConnections = {
                                            connectionsInitialTab = ProfileConnectionTab.FOLLOWERS
                                        },
                                        onBack = { navController.popBackStack() },
                                        onSignOut = { signOutUser(credentialManager, scope) }
                                    )
                                }

                                composable(ROUTE_ANALYTICS) {
                                    CreatorAnalyticsScreen(
                                        posts = myPosts,
                                        followersCount = displayedFollowersCount,
                                        followingCount = followingIds.size,
                                        onPostClick = { ranked -> detailPostId = ranked.post.id },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(ROUTE_CHAT) {
                                    ChatScreen(
                                        currentUserId = currentUserId,
                                        myProfile = profile,
                                        storyTrays = storyTrays,
                                        chatThreads = chatThreads,
                                        publicProfiles = publicProfiles,
                                        activePeer = activeChatPeer,
                                        activeMessagesState = activeChatMessagesState,
                                        onBack = {
                                            viewModel.closeActiveChat()
                                            navController.popBackStack()
                                        },
                                        onOpenStoryComposer = { showStoryComposer = true },
                                        onOpenStoryTray = { tray -> activeStoryAuthorId = tray.authorId },
                                        onOpenThread = viewModel::openChatWithThread,
                                        onOpenCreatorChat = viewModel::openChatWithCreator,
                                        onCloseConversation = viewModel::closeActiveChat,
                                        onSendMessage = { text, imageBase64 ->
                                            viewModel.sendChatMessage(text = text, imageBase64 = imageBase64)
                                        },
                                        onDeleteMessage = viewModel::deleteChatMessage,
                                        onOpenCreatorProfile = { uid ->
                                            if (uid == currentUserId) navigateToTab(ROUTE_PROFILE)
                                            else inspectedCreatorId = uid
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Tabbed Followers / Following / Posts / Likes sheet
                    val activeConnectionsTab = connectionsInitialTab
                    if (activeConnectionsTab != null) {
                        ConnectionsSheet(
                            initialTab = activeConnectionsTab,
                            profile = profile,
                            followersRefs = followersRefs,
                            followingRefs = followingRefs,
                            publicProfiles = publicProfiles,
                            myPosts = myPosts,
                            likedPosts = likedPosts,
                            followersCount = displayedFollowersCount,
                            followingIds = followingIds,
                            pendingFollowIds = pendingFollowIds,
                            followErrorMessage = followError,
                            onDismissFollowError = viewModel::clearFollowError,
                            onDismiss = {
                                viewModel.clearFollowError()
                                connectionsInitialTab = null
                            },
                            onToggleFollow = viewModel::toggleFollow,
                            onMessageCreator = { peer ->
                                connectionsInitialTab = null
                                openChatRoute(peer)
                            },
                            onOpenCreatorProfile = { uid ->
                                connectionsInitialTab = null
                                if (uid == currentUserId) {
                                    navigateToTab(ROUTE_PROFILE)
                                } else {
                                    inspectedCreatorId = uid
                                }
                            },
                            onOpenPost = { ranked ->
                                connectionsInitialTab = null
                                detailPostId = ranked.post.id
                            }
                        )
                    }

                    // Full-screen post detail modal overlay
                    val activeDetailPost: RankedPost? = remember(detailPostId, allRankedPosts) {
                        detailPostId?.let { id -> allRankedPosts.firstOrNull { it.post.id == id } }
                    }
                    if (activeDetailPost != null) {
                        PostDetailOverlay(
                            rankedPost = activeDetailPost,
                            isOwnPost = activeDetailPost.post.authorId == currentUserId,
                            onClose = { detailPostId = null },
                            onToggleLike = { viewModel.toggleLike(activeDetailPost) },
                            onToggleSave = { viewModel.toggleSave(activeDetailPost) },
                            onOpenComments = { viewModel.openComments(activeDetailPost.post.id) },
                            onToggleFollow = {
                                viewModel.toggleFollow(
                                    activeDetailPost.post.authorId,
                                    activeDetailPost.post.authorHandle,
                                    activeDetailPost.followingAuthor
                                )
                            },
                            onOpenCreatorProfile = {
                                val authorId = activeDetailPost.post.authorId
                                detailPostId = null
                                if (authorId == currentUserId) {
                                    navigateToTab(ROUTE_PROFILE)
                                } else {
                                    inspectedCreatorId = authorId
                                }
                            },
                            onDeletePost = { viewModel.deletePost(activeDetailPost.post.id) }
                        )
                    }

                    // Creator profile bottom sheet
                    val activeCreator = remember(inspectedCreatorId, publicProfiles) {
                        inspectedCreatorId?.let { uid -> publicProfiles.firstOrNull { it.userId == uid } }
                    }
                    if (activeCreator != null) {
                        val creatorPosts = remember(allRankedPosts, activeCreator.userId) {
                            allRankedPosts.filter { it.post.authorId == activeCreator.userId }
                        }
                        val creatorLocation = remember(sharedCreatorLocations, activeCreator.userId) {
                            sharedCreatorLocations.firstOrNull { it.userId == activeCreator.userId }
                        }
                        CreatorProfileSheet(
                            profile = activeCreator,
                            creatorPosts = creatorPosts,
                            isOwnProfile = activeCreator.userId == currentUserId,
                            isFollowing = activeCreator.userId in followingIds,
                            sharedLocation = creatorLocation,
                            onRouteToCreator = creatorLocation?.let { loc ->
                                {
                                    inspectedCreatorId = null
                                    viewModel.selectCreatorOnMap(loc.userId)
                                    navigateToTab(ROUTE_MAP)
                                }
                            },
                            onMessageCreator = {
                                val target = activeCreator
                                inspectedCreatorId = null
                                openChatRoute(target)
                            },
                            onDismiss = { inspectedCreatorId = null },
                            onToggleFollow = {
                                viewModel.toggleFollow(
                                    activeCreator.userId,
                                    activeCreator.handle,
                                    activeCreator.userId in followingIds
                                )
                            },
                            onPostClick = { ranked ->
                                inspectedCreatorId = null
                                detailPostId = ranked.post.id
                            }
                        )
                    }

                    // Comments bottom sheet
                    val commentsPost = remember(activeCommentsPostId, allRankedPosts) {
                        activeCommentsPostId?.let { id ->
                            allRankedPosts.firstOrNull { it.post.id == id }?.post
                        }
                    }
                    if (commentsPost != null) {
                        CommentsBottomSheet(
                            post = commentsPost,
                            commentsState = activeCommentsState,
                            avatarPhotoByUserId = avatarPhotoByUserId,
                            onDismiss = viewModel::closeComments,
                            onSendComment = { text -> viewModel.addComment(commentsPost, text) }
                        )
                    }

                    if (showStoryComposer) {
                        StoryComposerSheet(
                            isSubmitting = isMutating,
                            onDismiss = { showStoryComposer = false },
                            onPublishStory = { mediaType, caption, imageBase64, backgroundStyle ->
                                viewModel.publishStory(
                                    mediaType = mediaType,
                                    caption = caption,
                                    imageBase64 = imageBase64,
                                    backgroundStyle = backgroundStyle,
                                    onSuccess = { showStoryComposer = false }
                                )
                            }
                        )
                    }

                    val storyAuthorId = activeStoryAuthorId
                    if (storyAuthorId != null) {
                        StoryViewerOverlay(
                            trays = storyTrays,
                            initialAuthorId = storyAuthorId,
                            currentUserId = currentUserId,
                            storyViews = activeStoryViews,
                            isMutating = isMutating,
                            onMarkViewed = viewModel::markStoryViewed,
                            onOpenViews = viewModel::openStoryViews,
                            onDeleteStory = { storyId ->
                                viewModel.deleteStory(storyId) {
                                    activeStoryAuthorId = null
                                }
                            },
                            onReplyToStory = { story, text ->
                                viewModel.replyToStory(story, text)
                            },
                            onOpenAuthorProfile = { uid ->
                                activeStoryAuthorId = null
                                if (uid == currentUserId) navigateToTab(ROUTE_PROFILE)
                                else inspectedCreatorId = uid
                            },
                            onClose = {
                                viewModel.openStoryViews(null)
                                activeStoryAuthorId = null
                            }
                        )
                    }
                }
            }
        }
    }
}
