package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShareLocation
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.ComputedRoute
import com.example.data.model.CreatorLocation
import com.example.data.model.RouteTravelMode
import com.example.data.model.UiState
import com.example.location.LocationHelper
import com.example.location.RoutesApiClient
import com.example.ui.components.CreatorAvatar
import com.example.ui.theme.AmberSpark
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SurfaceElevated
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch

private enum class PendingLocationAction {
    LOCATE_ONLY,
    SHARE_PIN,
    ROUTE_TO_SELECTED
}

@Composable
fun MapScreen(
    currentUserId: String,
    sharedCreators: List<CreatorLocation>,
    mySharedLocation: CreatorLocation?,
    myDeviceLatLng: LatLng?,
    selectedCreatorId: String?,
    selectedTravelMode: RouteTravelMode,
    activeRouteState: UiState<ComputedRoute>?,
    followingIds: Set<String>,
    isMutating: Boolean,
    onDeviceLatLngUpdated: (LatLng) -> Unit,
    onShareLocation: (latLng: LatLng, cityLabel: String?, statusMessage: String?, approximateOnly: Boolean) -> Unit,
    onStopSharingLocation: () -> Unit,
    onSelectCreator: (String?) -> Unit,
    onSelectTravelMode: (RouteTravelMode) -> Unit,
    onComputeRoute: (CreatorLocation, RouteTravelMode) -> Unit,
    onClearRoute: () -> Unit,
    onOpenCreatorProfile: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasLocationPermission by remember { mutableStateOf(LocationHelper.hasAnyLocationPermission(context)) }
    var isFetchingGps by remember { mutableStateOf(false) }
    var showListMode by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var statusDraft by remember(mySharedLocation) { mutableStateOf(mySharedLocation?.statusMessage.orEmpty()) }
    var approximateOnly by remember(mySharedLocation) { mutableStateOf(mySharedLocation?.approximateOnly ?: false) }
    var pendingAction by remember { mutableStateOf<PendingLocationAction?>(null) }
    var gpsError by remember { mutableStateOf<String?>(null) }
    var showRouteSteps by remember { mutableStateOf(false) }

    val otherCreators = remember(sharedCreators, currentUserId, myDeviceLatLng) {
        val list = sharedCreators.filter { it.userId != currentUserId }
        if (myDeviceLatLng == null) list
        else list.sortedBy {
            LocationHelper.distanceMetersBetween(
                myDeviceLatLng.latitude,
                myDeviceLatLng.longitude,
                it.latitude,
                it.longitude
            )
        }
    }

    val selectedCreator = remember(sharedCreators, selectedCreatorId) {
        selectedCreatorId?.let { id -> sharedCreators.firstOrNull { it.userId == id } }
    }

    val defaultCenter = remember(myDeviceLatLng, mySharedLocation, otherCreators) {
        myDeviceLatLng
            ?: mySharedLocation?.let { LatLng(it.latitude, it.longitude) }
            ?: otherCreators.firstOrNull()?.let { LatLng(it.latitude, it.longitude) }
            ?: LatLng(37.7749, -122.4194)
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultCenter, 13f)
    }

    var mapsSdkReady by remember { mutableStateOf<Boolean?>(null) }
    var isMapLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        mapsSdkReady = RoutesApiClient.initializeMapsSdkSafely(context)
    }

    val runGpsAction: (PendingLocationAction) -> Unit = { action ->
        scope.launch {
            isFetchingGps = true
            gpsError = null
            val latLng = LocationHelper.fetchCurrentLatLng(context)
            isFetchingGps = false
            if (latLng == null) {
                gpsError = "Could not get GPS fix. Make sure device location is turned on."
            } else {
                onDeviceLatLngUpdated(latLng)
                when (action) {
                    PendingLocationAction.LOCATE_ONLY -> {
                        if (mapsSdkReady == true && isMapLoaded) {
                            runCatching {
                                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(latLng, 14f))
                            }
                        }
                    }
                    PendingLocationAction.SHARE_PIN -> {
                        val city = LocationHelper.reverseGeocodeCity(context, latLng.latitude, latLng.longitude)
                        onShareLocation(latLng, city, statusDraft, approximateOnly)
                        if (mapsSdkReady == true && isMapLoaded) {
                            runCatching {
                                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(latLng, 13.5f))
                            }
                        }
                    }
                    PendingLocationAction.ROUTE_TO_SELECTED -> {
                        selectedCreator?.let { onComputeRoute(it, selectedTravelMode) }
                    }
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        val action = pendingAction
        pendingAction = null
        if (granted && action != null) {
            runGpsAction(action)
        } else if (!granted) {
            gpsError = "Location permission denied. You can still browse shared creator pins on the map."
        }
    }

    fun requestOrRunGps(action: PendingLocationAction) {
        if (LocationHelper.hasAnyLocationPermission(context)) {
            hasLocationPermission = true
            runGpsAction(action)
        } else {
            pendingAction = action
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    // Fetch current location silently if permission was already granted
    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission && myDeviceLatLng == null) {
            val loc = LocationHelper.fetchCurrentLatLng(context)
            if (loc != null) {
                onDeviceLatLngUpdated(loc)
            }
        }
    }

    // Auto-frame camera when selected creator changes (and no route active)
    LaunchedEffect(selectedCreator?.userId, mapsSdkReady, isMapLoaded) {
        if (mapsSdkReady == true && isMapLoaded && selectedCreator != null && activeRouteState !is UiState.Success) {
            runCatching {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(
                        LatLng(selectedCreator.latitude, selectedCreator.longitude),
                        14f
                    )
                )
            }
        }
    }

    // Auto-fit bounds when route succeeds
    LaunchedEffect(activeRouteState, mapsSdkReady, isMapLoaded) {
        if (mapsSdkReady != true || !isMapLoaded) return@LaunchedEffect
        val route = (activeRouteState as? UiState.Success)?.data ?: return@LaunchedEffect
        val pts = buildList {
            myDeviceLatLng?.let { add(it) }
            route.points.forEach { add(LatLng(it.first, it.second)) }
            selectedCreator?.let { add(LatLng(it.latitude, it.longitude)) }
        }
        if (pts.size >= 2) {
            val boundsBuilder = LatLngBounds.Builder()
            pts.forEach { boundsBuilder.include(it) }
            runCatching {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 140)
                )
            }
        }
    }

    val mapsKeyConfigured = remember {
        RoutesApiClient.isMapsKeyConfigured() && RoutesApiClient.hasValidManifestMapsApiKey(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Header + Sharing Status Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MidnightSurface)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Creator Map & Routes",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${otherCreators.size} creators sharing nearby",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier
                            .clickable { showListMode = !showListMode }
                            .testTag("map_view_mode_toggle")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = if (showListMode) Icons.Filled.Map else Icons.AutoMirrored.Filled.FormatListBulleted,
                                contentDescription = if (showListMode) "Switch to map" else "Switch to list",
                                tint = NeonCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (showListMode) "Map" else "List",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Opt-In Location Sharing Strip
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceElevated,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (mySharedLocation != null) NeonCyan.copy(alpha = 0.55f) else BorderSubtle
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (mySharedLocation != null) Icons.Filled.ShareLocation else Icons.Filled.LocationOff,
                            contentDescription = null,
                            tint = if (mySharedLocation != null) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (mySharedLocation != null) {
                                    "Pin Live${mySharedLocation.cityLabel?.let { " • $it" }.orEmpty()}"
                                } else {
                                    "Your location is private"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = mySharedLocation?.statusMessage
                                    ?: if (mySharedLocation?.approximateOnly == true) "Approximate (~1km) area shared"
                                    else "Opt in so friends can find & route to you",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    if (mySharedLocation == null) {
                        Button(
                            onClick = { showShareDialog = true },
                            enabled = !isMutating && !isFetchingGps,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = PulseCoral, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("share_my_pin_button")
                        ) {
                            Text("Share Pin", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { showShareDialog = true },
                                enabled = !isMutating && !isFetchingGps,
                                modifier = Modifier.testTag("update_my_pin_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Update shared pin", tint = NeonCyan)
                            }
                            OutlinedButton(
                                onClick = onStopSharingLocation,
                                enabled = !isMutating,
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("stop_sharing_pin_button")
                            ) {
                                Text("Stop", color = PulseCoral, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            if (!mapsKeyConfigured) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AmberSpark.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AmberSpark.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = AmberSpark, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add a valid MAPS_API_KEY in AI Studio Secrets for Google Maps tiles & in-app Routes. Radar map & Google Maps navigation are active.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberSpark
                        )
                    }
                }
            }

            if (gpsError != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = gpsError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { gpsError = null }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Main Map + List Content (Adaptive split on Expanded screens >= 840dp)
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWideSplit = maxWidth >= 840.dp

            if (isWideSplit) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1.35f).fillMaxHeight()) {
                        CreatorGoogleMapPane(
                            creators = sharedCreators,
                            currentUserId = currentUserId,
                            selectedCreatorId = selectedCreatorId,
                            followingIds = followingIds,
                            hasLocationPermission = hasLocationPermission,
                            myDeviceLatLng = myDeviceLatLng,
                            defaultCenter = defaultCenter,
                            activeRoute = (activeRouteState as? UiState.Success)?.data,
                            cameraPositionState = cameraPositionState,
                            mapsSdkReady = mapsSdkReady,
                            isMapLoaded = isMapLoaded,
                            isFetchingGps = isFetchingGps,
                            onMapLoaded = { isMapLoaded = true },
                            onMarkerSelect = onSelectCreator,
                            onLocateMeClick = { requestOrRunGps(PendingLocationAction.LOCATE_ONLY) }
                        )
                    }
                    NearbyCreatorsListPane(
                        otherCreators = otherCreators,
                        myDeviceLatLng = myDeviceLatLng,
                        selectedCreator = selectedCreator,
                        selectedTravelMode = selectedTravelMode,
                        activeRouteState = activeRouteState,
                        followingIds = followingIds,
                        showRouteSteps = showRouteSteps,
                        onToggleRouteSteps = { showRouteSteps = !showRouteSteps },
                        onSelectCreator = onSelectCreator,
                        onSelectTravelMode = { mode ->
                            onSelectTravelMode(mode)
                            selectedCreator?.let { onComputeRoute(it, mode) }
                        },
                        onComputeRoute = { creator ->
                            if (myDeviceLatLng == null && mySharedLocation == null) {
                                onSelectCreator(creator.userId)
                                requestOrRunGps(PendingLocationAction.ROUTE_TO_SELECTED)
                            } else {
                                onComputeRoute(creator, selectedTravelMode)
                            }
                        },
                        onClearRoute = onClearRoute,
                        onOpenExternalMaps = { creator ->
                            LocationHelper.openExternalGoogleMapsDirections(
                                context,
                                creator.latitude,
                                creator.longitude,
                                selectedTravelMode
                            )
                        },
                        onOpenCreatorProfile = onOpenCreatorProfile,
                        onSharePinClick = { showShareDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(ObsidianBg)
                    )
                }
            } else if (showListMode) {
                NearbyCreatorsListPane(
                    otherCreators = otherCreators,
                    myDeviceLatLng = myDeviceLatLng,
                    selectedCreator = selectedCreator,
                    selectedTravelMode = selectedTravelMode,
                    activeRouteState = activeRouteState,
                    followingIds = followingIds,
                    showRouteSteps = showRouteSteps,
                    onToggleRouteSteps = { showRouteSteps = !showRouteSteps },
                    onSelectCreator = { id ->
                        onSelectCreator(id)
                        showListMode = false
                    },
                    onSelectTravelMode = { mode ->
                        onSelectTravelMode(mode)
                        selectedCreator?.let { onComputeRoute(it, mode) }
                    },
                    onComputeRoute = { creator ->
                        showListMode = false
                        if (myDeviceLatLng == null && mySharedLocation == null) {
                            onSelectCreator(creator.userId)
                            requestOrRunGps(PendingLocationAction.ROUTE_TO_SELECTED)
                        } else {
                            onComputeRoute(creator, selectedTravelMode)
                        }
                    },
                    onClearRoute = onClearRoute,
                    onOpenExternalMaps = { creator ->
                        LocationHelper.openExternalGoogleMapsDirections(
                            context,
                            creator.latitude,
                            creator.longitude,
                            selectedTravelMode
                        )
                    },
                    onOpenCreatorProfile = onOpenCreatorProfile,
                    onSharePinClick = { showShareDialog = true },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Compact Portrait: Full Map + Horizontal Nearby Strip + Selected Creator Route Card
                Box(modifier = Modifier.fillMaxSize()) {
                    CreatorGoogleMapPane(
                        creators = sharedCreators,
                        currentUserId = currentUserId,
                        selectedCreatorId = selectedCreatorId,
                        followingIds = followingIds,
                        hasLocationPermission = hasLocationPermission,
                        myDeviceLatLng = myDeviceLatLng,
                        defaultCenter = defaultCenter,
                        activeRoute = (activeRouteState as? UiState.Success)?.data,
                        cameraPositionState = cameraPositionState,
                        mapsSdkReady = mapsSdkReady,
                        isMapLoaded = isMapLoaded,
                        isFetchingGps = isFetchingGps,
                        onMapLoaded = { isMapLoaded = true },
                        onMarkerSelect = onSelectCreator,
                        onLocateMeClick = { requestOrRunGps(PendingLocationAction.LOCATE_ONLY) }
                    )

                    // Bottom Sheet-like Overlay for Nearby Strip or Selected Creator Route
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (selectedCreator != null) {
                            SelectedCreatorRouteCard(
                                creator = selectedCreator,
                                myDeviceLatLng = myDeviceLatLng,
                                selectedTravelMode = selectedTravelMode,
                                activeRouteState = activeRouteState,
                                isFollowing = selectedCreator.userId in followingIds,
                                showRouteSteps = showRouteSteps,
                                onToggleRouteSteps = { showRouteSteps = !showRouteSteps },
                                onDismiss = { onSelectCreator(null) },
                                onSelectTravelMode = { mode ->
                                    onSelectTravelMode(mode)
                                    if (myDeviceLatLng != null || mySharedLocation != null) {
                                        onComputeRoute(selectedCreator, mode)
                                    }
                                },
                                onComputeRoute = {
                                    if (myDeviceLatLng == null && mySharedLocation == null) {
                                        requestOrRunGps(PendingLocationAction.ROUTE_TO_SELECTED)
                                    } else {
                                        onComputeRoute(selectedCreator, selectedTravelMode)
                                    }
                                },
                                onClearRoute = onClearRoute,
                                onOpenExternalMaps = {
                                    LocationHelper.openExternalGoogleMapsDirections(
                                        context,
                                        selectedCreator.latitude,
                                        selectedCreator.longitude,
                                        selectedTravelMode
                                    )
                                },
                                onOpenProfile = { onOpenCreatorProfile(selectedCreator.userId) }
                            )
                        } else if (otherCreators.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(otherCreators, key = { it.userId }) { creator ->
                                    NearbyCreatorsQuickChip(
                                        creator = creator,
                                        myLatLng = myDeviceLatLng,
                                        onClick = { onSelectCreator(creator.userId) }
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MidnightSurface.copy(alpha = 0.94f),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = PulseCoral)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "No other creators sharing right now. Share your pin to let friends route to you!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showShareDialog) {
        ShareLocationDialog(
            initialStatus = statusDraft,
            initialApproximate = approximateOnly,
            onDismiss = { showShareDialog = false },
            onConfirm = { newStatus, newApprox ->
                statusDraft = newStatus
                approximateOnly = newApprox
                showShareDialog = false
                requestOrRunGps(PendingLocationAction.SHARE_PIN)
            }
        )
    }
}

@Composable
private fun CreatorGoogleMapPane(
    creators: List<CreatorLocation>,
    currentUserId: String,
    selectedCreatorId: String?,
    followingIds: Set<String>,
    hasLocationPermission: Boolean,
    myDeviceLatLng: LatLng?,
    defaultCenter: LatLng,
    activeRoute: ComputedRoute?,
    cameraPositionState: com.google.maps.android.compose.CameraPositionState,
    mapsSdkReady: Boolean?,
    isMapLoaded: Boolean,
    isFetchingGps: Boolean,
    onMapLoaded: () -> Unit,
    onMarkerSelect: (String?) -> Unit,
    onLocateMeClick: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        when (mapsSdkReady) {
            null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBg),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = NeonCyan)
                }
            }

            true -> {
                GoogleMap(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("google_map_canvas"),
                    cameraPositionState = cameraPositionState,
                    properties = MapProperties(
                        isMyLocationEnabled = hasLocationPermission,
                        mapType = MapType.NORMAL
                    ),
                    uiSettings = MapUiSettings(
                        zoomControlsEnabled = false,
                        myLocationButtonEnabled = false,
                        compassEnabled = true,
                        mapToolbarEnabled = false
                    ),
                    onMapLoaded = onMapLoaded,
                    onMapClick = { onMarkerSelect(null) }
                ) {
                    // Render route polyline if computed
                    if (activeRoute != null && activeRoute.points.size >= 2) {
                        val routeLatLngs = remember(activeRoute) {
                            activeRoute.points.map { LatLng(it.first, it.second) }
                        }
                        Polyline(
                            points = routeLatLngs,
                            color = Color(0xFF0A192F),
                            width = 20f
                        )
                        Polyline(
                            points = routeLatLngs,
                            color = NeonCyan,
                            width = 12f
                        )
                    }

                    // Render each sharing creator's marker
                    creators.forEach { creator ->
                        val isMe = creator.userId == currentUserId
                        val isSelected = creator.userId == selectedCreatorId
                        val isFollowing = creator.userId in followingIds

                        val markerState = remember(creator.userId) {
                            MarkerState(position = LatLng(creator.latitude, creator.longitude))
                        }
                        LaunchedEffect(creator.latitude, creator.longitude) {
                            markerState.position = LatLng(creator.latitude, creator.longitude)
                        }

                        val hue = when {
                            isMe -> BitmapDescriptorFactory.HUE_AZURE
                            isSelected -> BitmapDescriptorFactory.HUE_ROSE
                            isFollowing -> BitmapDescriptorFactory.HUE_CYAN
                            else -> BitmapDescriptorFactory.HUE_ORANGE
                        }
                        val markerIcon = remember(isMapLoaded, hue) {
                            if (isMapLoaded) {
                                runCatching { BitmapDescriptorFactory.defaultMarker(hue) }.getOrNull()
                            } else {
                                null
                            }
                        }

                        Marker(
                            state = markerState,
                            title = if (isMe) "You (@${creator.handle})" else "@${creator.handle}",
                            snippet = creator.statusMessage ?: creator.cityLabel ?: creator.displayName,
                            icon = markerIcon,
                            onClick = {
                                if (!isMe) {
                                    onMarkerSelect(creator.userId)
                                }
                                false
                            }
                        )
                    }

                    // Also render a local GPS origin marker if route active & user isn't publicly sharing
                    if (myDeviceLatLng != null && creators.none { it.userId == currentUserId }) {
                        val myState = remember { MarkerState(position = myDeviceLatLng) }
                        LaunchedEffect(myDeviceLatLng) { myState.position = myDeviceLatLng }
                        val myIcon = remember(isMapLoaded) {
                            if (isMapLoaded) {
                                runCatching {
                                    BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                                }.getOrNull()
                            } else {
                                null
                            }
                        }
                        Marker(
                            state = myState,
                            title = "Your Location",
                            icon = myIcon
                        )
                    }
                }
            }

            false -> {
                CreatorRadarFallbackPane(
                    creators = creators,
                    currentUserId = currentUserId,
                    selectedCreatorId = selectedCreatorId,
                    centerLatLng = myDeviceLatLng ?: defaultCenter,
                    onMarkerSelect = onMarkerSelect
                )
            }
        }

        // Locate Me FAB
        Surface(
            shape = CircleShape,
            color = MidnightSurface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, BorderSubtle),
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp)
                .size(48.dp)
                .clip(CircleShape)
                .clickable(enabled = !isFetchingGps, onClick = onLocateMeClick)
                .testTag("map_locate_me_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isFetchingGps) {
                    CircularProgressIndicator(
                        color = NeonCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = "Center on my location",
                        tint = NeonCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun CreatorRadarFallbackPane(
    creators: List<CreatorLocation>,
    currentUserId: String,
    selectedCreatorId: String?,
    centerLatLng: LatLng,
    onMarkerSelect: (String?) -> Unit
) {
    val otherCreators = remember(creators, currentUserId) {
        creators.filter { it.userId != currentUserId }
    }
    val selectedCreator = remember(otherCreators, selectedCreatorId) {
        selectedCreatorId?.let { id -> otherCreators.firstOrNull { it.userId == id } }
    }
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0D18))
            .clickable { onMarkerSelect(null) }
            .testTag("creator_radar_fallback_canvas")
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val cx = widthPx / 2f
        val cy = heightPx * 0.43f
        val maxRadius = (minOf(widthPx, heightPx) * 0.36f).coerceAtLeast(80f)

        val maxDistance = remember(otherCreators, centerLatLng) {
            otherCreators.maxOfOrNull {
                LocationHelper.distanceMetersBetween(
                    centerLatLng.latitude,
                    centerLatLng.longitude,
                    it.latitude,
                    it.longitude
                )
            }?.coerceAtLeast(1500f) ?: 5000f
        }

        val pinOffsets = remember(otherCreators, centerLatLng, cx, cy, maxRadius, maxDistance) {
            otherCreators.mapIndexed { idx, creator ->
                val dist = LocationHelper.distanceMetersBetween(
                    centerLatLng.latitude,
                    centerLatLng.longitude,
                    creator.latitude,
                    creator.longitude
                )
                val normalized = (dist / maxDistance).coerceIn(0.24f, 0.96f)
                val dLat = creator.latitude - centerLatLng.latitude
                val dLng = creator.longitude - centerLatLng.longitude
                val angle = if (dLat == 0.0 && dLng == 0.0) {
                    (idx * 1.35)
                } else {
                    kotlin.math.atan2(-dLat, dLng)
                }
                val px = cx + (normalized * maxRadius * kotlin.math.cos(angle)).toFloat()
                val py = cy + (normalized * maxRadius * kotlin.math.sin(angle)).toFloat()
                creator to Offset(px, py)
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridStep = 44.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(Color.White.copy(alpha = 0.04f), Offset(x, 0f), Offset(x, size.height), 1f)
                x += gridStep
            }
            var y = 0f
            while (y < size.height) {
                drawLine(Color.White.copy(alpha = 0.04f), Offset(0f, y), Offset(size.width, y), 1f)
                y += gridStep
            }

            listOf(0.35f, 0.68f, 1.0f).forEach { factor ->
                drawCircle(
                    color = NeonCyan.copy(alpha = 0.22f),
                    radius = maxRadius * factor,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            if (selectedCreator != null) {
                val targetOffset = pinOffsets.firstOrNull { it.first.userId == selectedCreator.userId }?.second
                if (targetOffset != null) {
                    drawLine(
                        color = PulseCoral,
                        start = Offset(cx, cy),
                        end = targetOffset,
                        strokeWidth = 3.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                    )
                }
            }
        }

        // Center You Pin
        Surface(
            shape = CircleShape,
            color = NeonCyan.copy(alpha = 0.22f),
            border = BorderStroke(2.dp, NeonCyan),
            modifier = Modifier
                .offset {
                    val half = with(density) { 20.dp.roundToPx() }
                    IntOffset(cx.toInt() - half, cy.toInt() - half)
                }
                .size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.MyLocation, contentDescription = "Your center", tint = NeonCyan, modifier = Modifier.size(18.dp))
            }
        }

        // Nearby Creator Pins
        pinOffsets.forEach { (creator, pt) ->
            val isSelected = creator.userId == selectedCreatorId
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset {
                        val halfW = with(density) { 36.dp.roundToPx() }
                        val halfH = with(density) { 24.dp.roundToPx() }
                        IntOffset(pt.x.toInt() - halfW, pt.y.toInt() - halfH)
                    }
                    .width(72.dp)
                    .clickable { onMarkerSelect(creator.userId) }
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) PulseCoral else MidnightSurface,
                    border = BorderStroke(2.dp, if (isSelected) Color.White else NeonCyan),
                    shadowElevation = 6.dp
                ) {
                    Box(modifier = Modifier.padding(2.dp)) {
                        CreatorAvatar(
                            avatarKey = creator.avatarKey,
                            displayName = creator.displayName,
                            size = 34.dp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = "@${creator.handle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NearbyCreatorsQuickChip(
    creator: CreatorLocation,
    myLatLng: LatLng?,
    onClick: () -> Unit
) {
    val distanceText = remember(creator, myLatLng) {
        myLatLng?.let {
            LocationHelper.formatDistance(
                LocationHelper.distanceMetersBetween(it.latitude, it.longitude, creator.latitude, creator.longitude)
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MidnightSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier
            .width(210.dp)
            .clickable(onClick = onClick)
            .testTag("nearby_chip_${creator.userId}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CreatorAvatar(
                avatarKey = creator.avatarKey,
                displayName = creator.displayName,
                size = 42.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "@${creator.handle}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(distanceText, creator.cityLabel).joinToString(" • ")
                        .ifEmpty { creator.statusMessage ?: "Nearby" },
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Filled.Directions, contentDescription = "Select for route", tint = PulseCoral, modifier = Modifier.size(20.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedCreatorRouteCard(
    creator: CreatorLocation,
    myDeviceLatLng: LatLng?,
    selectedTravelMode: RouteTravelMode,
    activeRouteState: UiState<ComputedRoute>?,
    isFollowing: Boolean,
    showRouteSteps: Boolean,
    onToggleRouteSteps: () -> Unit,
    onDismiss: () -> Unit,
    onSelectTravelMode: (RouteTravelMode) -> Unit,
    onComputeRoute: () -> Unit,
    onClearRoute: () -> Unit,
    onOpenExternalMaps: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val straightLineDist = remember(creator, myDeviceLatLng) {
        myDeviceLatLng?.let {
            LocationHelper.formatDistance(
                LocationHelper.distanceMetersBetween(it.latitude, it.longitude, creator.latitude, creator.longitude)
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MidnightSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, BorderSubtle),
        shadowElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("selected_creator_route_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                CreatorAvatar(
                    avatarKey = creator.avatarKey,
                    displayName = creator.displayName,
                    size = 46.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = creator.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isFollowing) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = NeonCyan.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "Following",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = buildString {
                            append("@${creator.handle}")
                            straightLineDist?.let { append(" • $it away") }
                            creator.cityLabel?.let { append(" • $it") }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onOpenProfile, modifier = Modifier.testTag("map_creator_profile_btn")) {
                    Icon(Icons.Filled.Person, contentDescription = "View profile", tint = Color.White)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("map_creator_close_btn")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close card", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (!creator.statusMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "“${creator.statusMessage}”",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Travel Mode Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RouteTravelMode.entries.forEach { mode ->
                    val selected = mode == selectedTravelMode
                    val icon = when (mode) {
                        RouteTravelMode.WALK -> Icons.Filled.DirectionsWalk
                        RouteTravelMode.DRIVE -> Icons.Filled.DirectionsCar
                        RouteTravelMode.TWO_WHEELER -> Icons.Filled.DirectionsBike
                        RouteTravelMode.TRANSIT -> Icons.Filled.DirectionsTransit
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectTravelMode(mode) },
                        label = { Text(mode.label) },
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan,
                            selectedLabelColor = Color(0xFF002022),
                            selectedLeadingIconColor = Color(0xFF002022)
                        ),
                        modifier = Modifier.testTag("route_mode_${mode.name.lowercase()}")
                    )
                }
            }

            // Route Status / ETA / Turn-by-turn steps
            when (activeRouteState) {
                is UiState.Loading -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        color = NeonCyan,
                        trackColor = SurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
                is UiState.Error -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = activeRouteState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                is UiState.Success -> {
                    val route = activeRouteState.data
                    if (route.destinationUserId == creator.userId) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NeonCyan.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { if (route.steps.isNotEmpty()) onToggleRouteSteps() },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${LocationHelper.formatDurationSeconds(route.durationSeconds)} • ${LocationHelper.formatDistance(route.distanceMeters)}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = NeonCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Google Route (${route.travelMode.label})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (route.steps.isNotEmpty()) {
                                            IconButton(onClick = onToggleRouteSteps, modifier = Modifier.size(32.dp)) {
                                                Icon(
                                                    imageVector = if (showRouteSteps) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                                    contentDescription = "Toggle route steps",
                                                    tint = NeonCyan
                                                )
                                            }
                                        }
                                        IconButton(onClick = onClearRoute, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Filled.Close, contentDescription = "Clear route", tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }

                                AnimatedVisibility(visible = showRouteSteps && route.steps.isNotEmpty()) {
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 130.dp)
                                            .padding(top = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        items(route.steps) { step ->
                                            HorizontalDivider(color = BorderSubtle)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = step.instruction,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color.White,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = LocationHelper.formatDistance(step.distanceMeters),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = NeonCyan
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                null -> Unit
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onComputeRoute,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PulseCoral, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("compute_inapp_route_button")
                ) {
                    Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Get Route", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onOpenExternalMaps,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_external_maps_button")
                ) {
                    Icon(Icons.Filled.Navigation, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Google Maps", color = NeonCyan)
                }
            }
        }
    }
}

@Composable
private fun NearbyCreatorsListPane(
    otherCreators: List<CreatorLocation>,
    myDeviceLatLng: LatLng?,
    selectedCreator: CreatorLocation?,
    selectedTravelMode: RouteTravelMode,
    activeRouteState: UiState<ComputedRoute>?,
    followingIds: Set<String>,
    showRouteSteps: Boolean,
    onToggleRouteSteps: () -> Unit,
    onSelectCreator: (String?) -> Unit,
    onSelectTravelMode: (RouteTravelMode) -> Unit,
    onComputeRoute: (CreatorLocation) -> Unit,
    onClearRoute: () -> Unit,
    onOpenExternalMaps: (CreatorLocation) -> Unit,
    onOpenCreatorProfile: (String) -> Unit,
    onSharePinClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(14.dp)) {
        if (selectedCreator != null) {
            SelectedCreatorRouteCard(
                creator = selectedCreator,
                myDeviceLatLng = myDeviceLatLng,
                selectedTravelMode = selectedTravelMode,
                activeRouteState = activeRouteState,
                isFollowing = selectedCreator.userId in followingIds,
                showRouteSteps = showRouteSteps,
                onToggleRouteSteps = onToggleRouteSteps,
                onDismiss = { onSelectCreator(null) },
                onSelectTravelMode = onSelectTravelMode,
                onComputeRoute = { onComputeRoute(selectedCreator) },
                onClearRoute = onClearRoute,
                onOpenExternalMaps = { onOpenExternalMaps(selectedCreator) },
                onOpenProfile = { onOpenCreatorProfile(selectedCreator.userId) }
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        Text(
            text = "Nearby Bluetip Creators",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (otherCreators.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(Icons.Filled.ShareLocation, contentDescription = null, tint = PulseCoral, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "No shared creator pins nearby yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Share your pin so friends and creators in your city can find you and route to meet up.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onSharePinClick,
                        colors = ButtonDefaults.buttonColors(containerColor = PulseCoral)
                    ) {
                        Text("Share My Pin")
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(otherCreators, key = { it.userId }) { creator ->
                    val dist = myDeviceLatLng?.let {
                        LocationHelper.formatDistance(
                            LocationHelper.distanceMetersBetween(it.latitude, it.longitude, creator.latitude, creator.longitude)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(
                            width = if (creator.userId == selectedCreator?.userId) 1.5.dp else 1.dp,
                            color = if (creator.userId == selectedCreator?.userId) NeonCyan else BorderSubtle
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectCreator(creator.userId) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CreatorAvatar(creator.avatarKey, creator.displayName, size = 48.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${creator.displayName} (@${creator.handle})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = listOfNotNull(dist, creator.cityLabel, creator.statusMessage)
                                        .joinToString(" • ")
                                        .ifEmpty { "Sharing live pin" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NeonCyan,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onComputeRoute(creator) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = PulseCoral),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("Route", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareLocationDialog(
    initialStatus: String,
    initialApproximate: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (status: String, approximateOnly: Boolean) -> Unit
) {
    var status by remember { mutableStateOf(initialStatus) }
    var approximateOnly by remember { mutableStateOf(initialApproximate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        icon = { Icon(Icons.Filled.ShareLocation, contentDescription = null, tint = NeonCyan) },
        title = { Text("Share Location with Creators") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Only signed-in Bluetip users can see your pin while sharing is turned on. You can stop sharing anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = status,
                    onValueChange = { status = it.take(100) },
                    label = { Text("Meetup / Vibe Note (optional)") },
                    placeholder = { Text("e.g., Filming downtown till 6 PM") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_location_status_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Neighborhood Privacy",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Round coordinates to ~1 km area instead of exact spot",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = approximateOnly,
                        onCheckedChange = { approximateOnly = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NeonCyan)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(status, approximateOnly) },
                colors = ButtonDefaults.buttonColors(containerColor = PulseCoral),
                modifier = Modifier.testTag("confirm_share_location_button")
            ) {
                Text("Share Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
