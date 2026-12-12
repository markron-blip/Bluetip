package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.data.model.ComputedRoute
import com.example.data.model.RouteStep
import com.example.data.model.RouteTravelMode
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.roundToInt

object LocationHelper {

    fun hasAnyLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    fun hasFineLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLatLng(context: Context): LatLng? {
        if (!hasAnyLocationPermission(context)) return null
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val priority = if (hasFineLocationPermission(context)) {
                Priority.PRIORITY_HIGH_ACCURACY
            } else {
                Priority.PRIORITY_BALANCED_POWER_ACCURACY
            }

            val current = suspendCancellableCoroutine<Location?> { cont ->
                val tokenSource = CancellationTokenSource()
                cont.invokeOnCancellation { tokenSource.cancel() }
                client.getCurrentLocation(priority, tokenSource.token)
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }
            if (current != null) return LatLng(current.latitude, current.longitude)

            val last = suspendCancellableCoroutine<Location?> { cont ->
                client.lastLocation
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }
            last?.let { LatLng(it.latitude, it.longitude) }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun reverseGeocodeCity(context: Context, lat: Double, lng: Double): String? =
        withContext(Dispatchers.IO) {
            if (!Geocoder.isPresent()) return@withContext null
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lng, 1) { addresses ->
                            if (cont.isActive) cont.resume(addresses.firstOrNull())
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
                }
                val parts = listOfNotNull(
                    address?.subLocality?.takeIf { it.isNotBlank() },
                    address?.locality?.takeIf { it.isNotBlank() } ?: address?.adminArea?.takeIf { it.isNotBlank() }
                ).distinct()
                parts.joinToString(", ").take(80).ifBlank { null }
            } catch (_: Exception) {
                null
            }
        }

    fun roundApproximate(lat: Double, lng: Double): Pair<Double, Double> {
        val roundedLat = (lat * 100.0).roundToInt() / 100.0
        val roundedLng = (lng * 100.0).roundToInt() / 100.0
        return roundedLat to roundedLng
    }

    fun distanceMetersBetween(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        val results = FloatArray(1)
        Location.distanceBetween(lat1, lng1, lat2, lng2, results)
        return results[0]
    }

    fun formatDistance(meters: Number): String {
        val m = meters.toDouble()
        return when {
            m < 1000.0 -> "${m.roundToInt()} m"
            m < 10_000.0 -> String.format(Locale.US, "%.1f km", m / 1000.0)
            else -> "${(m / 1000.0).roundToInt()} km"
        }
    }

    fun formatDurationSeconds(seconds: Long): String {
        val totalMinutes = (seconds / 60L).coerceAtLeast(1L)
        return if (totalMinutes < 60L) {
            "$totalMinutes min"
        } else {
            val hours = totalMinutes / 60L
            val mins = totalMinutes % 60L
            if (mins == 0L) "${hours}h" else "${hours}h ${mins}m"
        }
    }

    fun openExternalGoogleMapsDirections(
        context: Context,
        destinationLat: Double,
        destinationLng: Double,
        travelMode: RouteTravelMode
    ) {
        val uri = Uri.parse(
            "https://www.google.com/maps/dir/?api=1&destination=$destinationLat,$destinationLng&travelmode=${
                when (travelMode) {
                    RouteTravelMode.WALK -> "walking"
                    RouteTravelMode.DRIVE, RouteTravelMode.TWO_WHEELER -> "driving"
                    RouteTravelMode.TRANSIT -> "transit"
                }
            }"
        )
        val mapIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            if (mapIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(mapIntent)
            } else {
                context.startActivity(fallbackIntent)
            }
        } catch (_: Exception) {
            // No browser or Maps app available
        }
    }
}

object RoutesApiClient {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    fun isMapsKeyFormatValid(rawKey: String?): Boolean {
        val key = rawKey?.trim().orEmpty()
        return key.startsWith("AIza") &&
            key.length >= 30 &&
            key != "MY_MAPS_API_KEY" &&
            key.toDoubleOrNull() == null
    }

    fun isMapsKeyConfigured(): Boolean = isMapsKeyFormatValid(BuildConfig.MAPS_API_KEY)

    fun hasValidManifestMapsApiKey(context: Context): Boolean {
        return try {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getApplicationInfo(
                    context.packageName,
                    PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
            }
            val manifestKey = appInfo.metaData?.getString("com.google.android.geo.API_KEY")
            isMapsKeyFormatValid(manifestKey)
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun initializeMapsSdkSafely(context: Context): Boolean = withContext(Dispatchers.Main) {
        if (!isMapsKeyConfigured() || !hasValidManifestMapsApiKey(context)) {
            return@withContext false
        }
        try {
            val playStatus = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
            if (playStatus != ConnectionResult.SUCCESS) {
                return@withContext false
            }
            suspendCancellableCoroutine { cont ->
                try {
                    MapsInitializer.initialize(context.applicationContext, MapsInitializer.Renderer.LATEST) {
                        if (cont.isActive) cont.resume(true)
                    }
                } catch (_: Throwable) {
                    if (cont.isActive) cont.resume(false)
                }
            }
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun computeRoute(
        origin: LatLng,
        destinationUserId: String,
        destinationHandle: String,
        destination: LatLng,
        travelMode: RouteTravelMode
    ): Result<ComputedRoute> = withContext(Dispatchers.IO) {
        if (!isMapsKeyConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Add MAPS_API_KEY in AI Studio Secrets to calculate live Google Routes.")
            )
        }

        try {
            val payload = JSONObject().apply {
                put(
                    "origin",
                    JSONObject().put(
                        "location",
                        JSONObject().put(
                            "latLng",
                            JSONObject()
                                .put("latitude", origin.latitude)
                                .put("longitude", origin.longitude)
                        )
                    )
                )
                put(
                    "destination",
                    JSONObject().put(
                        "location",
                        JSONObject().put(
                            "latLng",
                            JSONObject()
                                .put("latitude", destination.latitude)
                                .put("longitude", destination.longitude)
                        )
                    )
                )
                put("travelMode", travelMode.apiValue)
                if (travelMode == RouteTravelMode.DRIVE || travelMode == RouteTravelMode.TWO_WHEELER) {
                    put("routingPreference", "TRAFFIC_AWARE")
                }
                put("computeAlternativeRoutes", false)
                put("units", "METRIC")
            }

            val request = Request.Builder()
                .url("https://routes.googleapis.com/directions/v2:computeRoutes")
                .addHeader("Content-Type", "application/json")
                .addHeader("X-Goog-Api-Key", BuildConfig.MAPS_API_KEY)
                .addHeader(
                    "X-Goog-FieldMask",
                    "routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline,routes.legs.steps.navigationInstruction,routes.legs.steps.distanceMeters"
                )
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiError = runCatching {
                        JSONObject(rawBody).optJSONObject("error")?.optString("message")
                    }.getOrNull()
                    return@withContext Result.failure(
                        IllegalStateException(
                            apiError?.takeIf { it.isNotBlank() }
                                ?: "Routes API returned HTTP ${response.code}"
                        )
                    )
                }

                val root = JSONObject(rawBody)
                val routes = root.optJSONArray("routes") ?: JSONArray()
                if (routes.length() == 0) {
                    return@withContext Result.failure(
                        IllegalStateException("No ${travelMode.label.lowercase()} route found between these locations.")
                    )
                }

                val firstRoute = routes.getJSONObject(0)
                val distanceMeters = firstRoute.optInt("distanceMeters", 0)
                val durationRaw = firstRoute.optString("duration", "0s")
                val durationSeconds = durationRaw.removeSuffix("s").toDoubleOrNull()?.roundToInt()?.toLong() ?: 0L
                val encodedPolyline = firstRoute.optJSONObject("polyline")?.optString("encodedPolyline").orEmpty()
                val decodedPoints = decodeEncodedPolyline(encodedPolyline)

                val steps = mutableListOf<RouteStep>()
                val legs = firstRoute.optJSONArray("legs")
                if (legs != null && legs.length() > 0) {
                    val legSteps = legs.getJSONObject(0).optJSONArray("steps")
                    if (legSteps != null) {
                        for (i in 0 until legSteps.length()) {
                            val stepObj = legSteps.getJSONObject(i)
                            val instruction = stepObj.optJSONObject("navigationInstruction")
                                ?.optString("instructions")
                                .orEmpty()
                                .trim()
                            val stepDist = stepObj.optInt("distanceMeters", 0)
                            if (instruction.isNotEmpty()) {
                                steps.add(RouteStep(instruction = instruction, distanceMeters = stepDist))
                            }
                        }
                    }
                }

                Result.success(
                    ComputedRoute(
                        destinationUserId = destinationUserId,
                        destinationHandle = destinationHandle,
                        travelMode = travelMode,
                        distanceMeters = distanceMeters,
                        durationSeconds = durationSeconds,
                        points = decodedPoints,
                        steps = steps
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun decodeEncodedPolyline(encoded: String): List<Pair<Double, Double>> {
        if (encoded.isEmpty()) return emptyList()
        val poly = mutableListOf<Pair<Double, Double>>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0

        while (index < len) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                if (index >= len) break
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dLat = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
            lat += dLat

            shift = 0
            result = 0
            do {
                if (index >= len) break
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dLng = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
            lng += dLng

            poly.add((lat / 1e5) to (lng / 1e5))
        }
        return poly
    }
}
