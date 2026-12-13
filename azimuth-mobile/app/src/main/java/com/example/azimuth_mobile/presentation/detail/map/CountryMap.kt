package com.example.azimuth_mobile.presentation.detail.map

import android.os.Bundle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.BackgroundLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory.fillColor
import org.maplibre.android.style.layers.PropertyFactory.fillOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import kotlin.coroutines.resume
import org.maplibre.android.style.layers.PropertyFactory.backgroundColor as mapBackgroundColor

private const val COUNTRY_SOURCE = "country-outlines"
private const val COUNTRIES_LAYER = "countries-fill"
private const val SELECTED_LAYER = "selected-country-fill"
private const val BORDERS_LAYER = "country-borders"
private const val COUNTRY_ASSET = "countries.geojson"

private val MapCornerShape = RoundedCornerShape(24.dp)
private val parsedCountries = mutableMapOf<String, kotlinx.coroutines.Deferred<FeatureCollection>>()

/** Карта страны на MapLibre: подсвечивает выбранную страну и подстраивает камеру под её границы. */
@Composable
fun CountryMap(
    countryName: String,
    countryCode: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = androidx.compose.material3.MaterialTheme.colorScheme
    val isDarkTheme = isSystemInDarkTheme()
    val mapBackground = if (isDarkTheme) {
        androidx.compose.ui.graphics.lerp(colors.background, colors.surface, 0.42f)
    } else {
        androidx.compose.ui.graphics.lerp(colors.background, colors.outline, 0.42f)
    }
    val mapBackgroundColor = mapBackground.toArgb()
    val mapView = remember(context) {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).apply {
            onCreate(Bundle())
            setBackgroundColor(mapBackgroundColor)
        }
    }
    val config = remember(countryName, countryCode, colors) {
        CountryMapConfig(
            countryName = countryName,
            countryCode = countryCode.trim().uppercase(),
            background = mapBackgroundColor,
            countryBorder = colors.outline.toArgb(),
            selectedFill = colors.primary.toArgb(),
            unselectedFill = colors.surfaceVariant.toArgb()
        )
    }
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_START -> mapView.onStart()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        when (lifecycleOwner.lifecycle.currentState) {
            Lifecycle.State.RESUMED -> mapView.onResume()
            Lifecycle.State.STARTED -> mapView.onStart()
            else -> Unit
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    LaunchedEffect(mapView, config) {
        mapView.awaitMap().configureCountryMap(context.applicationContext, config)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(MapCornerShape)
    ) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { view -> view.setBackgroundColor(mapBackgroundColor) }
        )
    }
}

/** Параметры отрисовки карты: цвета темы и данные выбранной страны. */
private data class CountryMapConfig(
    val countryName: String,
    val countryCode: String,
    val background: Int,
    val countryBorder: Int,
    val selectedFill: Int,
    val unselectedFill: Int
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
private suspend fun MapLibreMap.configureCountryMap(
    context: android.content.Context,
    config: CountryMapConfig
) = coroutineScope {
    uiSettings.apply {
        isScrollGesturesEnabled = true
        isZoomGesturesEnabled = true
        isRotateGesturesEnabled = false
        isTiltGesturesEnabled = false
        isLogoEnabled = false
        isAttributionEnabled = false
    }
    val countries = loadCountries(context).await()
    val style = suspendCancellableCoroutine<org.maplibre.android.maps.Style> { continuation ->
        setStyle(org.maplibre.android.maps.Style.Builder()) { loadedStyle ->
            if (continuation.isActive) continuation.resume(loadedStyle) {}
        }
    }
    style.addLayer(
        BackgroundLayer("map-background").withProperties(
            mapBackgroundColor(config.background)
        )
    )
    val selectedFeature = findSelectedFeature(countries, config.countryName, config.countryCode)
    style.addSource(GeoJsonSource(COUNTRY_SOURCE, countries))
    style.addLayer(
        FillLayer(COUNTRIES_LAYER, COUNTRY_SOURCE).withProperties(
            fillColor(config.unselectedFill),
            fillOpacity(1f)
        )
    )
    style.addLayer(
        LineLayer(BORDERS_LAYER, COUNTRY_SOURCE).withProperties(
            lineColor(config.countryBorder),
            lineWidth(0.7f)
        )
    )
    selectedFeature?.let { feature ->
        val selectedAdmin = feature.getStringProperty("ADMIN")
            ?: feature.getStringProperty("NAME")
        val adminProperty = if (feature.getStringProperty("ADMIN") != null) "ADMIN" else "NAME"
        if (selectedAdmin != null) {
            style.addLayer(
                FillLayer(SELECTED_LAYER, COUNTRY_SOURCE)
                    .withFilter(
                        Expression.eq(Expression.get(adminProperty), Expression.literal(selectedAdmin))
                    )
                    .withProperties(fillColor(config.selectedFill), fillOpacity(1f))
            )
        }
    }

    val focus = countryFocus(selectedFeature)
    cameraPosition = CameraPosition.Builder()
        .target(focus)
        .zoom(countryZoom(selectedFeature))
        .build()
}

private fun loadCountries(context: android.content.Context): kotlinx.coroutines.Deferred<FeatureCollection> {
    val appContext = context.applicationContext
    return synchronized(parsedCountries) {
        val existing = parsedCountries[appContext.packageName]?.takeUnless { it.isCancelled }
        if (existing != null) {
            existing
        } else {
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
                .async {
                    val json = appContext.assets.open(COUNTRY_ASSET).bufferedReader().use { it.readText() }
                    FeatureCollection.fromJson(json)
                }.also { deferred ->
                    parsedCountries[appContext.packageName] = deferred
                    deferred.invokeOnCompletion { error ->
                        if (error != null) {
                            synchronized(parsedCountries) {
                                if (parsedCountries[appContext.packageName] === deferred) {
                                    parsedCountries.remove(appContext.packageName)
                                }
                            }
                        }
                    }
                }
        }
    }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
private suspend fun MapView.awaitMap(): MapLibreMap =
    suspendCancellableCoroutine { continuation ->
        getMapAsync { map ->
            if (continuation.isActive) continuation.resume(map) {}
        }
    }

private fun normalizeCountryName(value: String): String =
    value.trim().lowercase().replace(Regex("\\s+"), " ")

private fun findSelectedFeature(
    collection: FeatureCollection,
    countryName: String,
    countryCode: String
): Feature? {
    val normalizedName = normalizeCountryName(countryName)
    val matchingName = collection.features().orEmpty().firstOrNull { feature ->
        val admin = feature.getStringProperty("ADMIN")
        val name = feature.getStringProperty("NAME")
        normalizeCountryName(admin) == normalizedName ||
            normalizeCountryName(name) == normalizedName ||
            isCountryAliasMatch(normalizedName, normalizeCountryName(admin)) ||
            isCountryAliasMatch(normalizedName, normalizeCountryName(name))
    }
    return matchingName ?: collection.features().orEmpty().firstOrNull { feature ->
        val isoA2 = feature.getStringProperty("ISO_A2")
        val isoA2Eh = feature.getStringProperty("ISO_A2_EH")
        isoA2 == countryCode || isoA2Eh == countryCode
    }
}

private fun isCountryAliasMatch(countryName: String, geoJsonName: String): Boolean = when (countryName) {
    "united states" -> geoJsonName == "united states of america"
    "hong kong (china)" -> geoJsonName == "hong kong"
    "czech republic" -> geoJsonName == "czechia"
    "uae" -> geoJsonName == "united arab emirates"
    else -> false
}

private fun countryFocus(selectedFeature: Feature?): LatLng {
    val coordinates = selectedFeature?.let(::coordinatesForFeature).orEmpty()
    if (coordinates.isEmpty()) return LatLng(0.0, 0.0)

    val latitudes = coordinates.map { it.second }
    val longitudeArc = smallestLongitudeArc(
        coordinates.map { normalizeLongitude(it.first) }.sorted()
    )
    return LatLng(
        (latitudes.min() + latitudes.max()) / 2.0,
        longitudeArc.center
    )
}

private fun countryZoom(selectedFeature: Feature?): Double {
    val coordinates = selectedFeature?.let(::coordinatesForFeature).orEmpty()
    if (coordinates.isEmpty()) return 4.0

    val latitudes = coordinates.map { it.second }
    val latitudeSpan = (latitudes.max() - latitudes.min()).coerceAtLeast(0.15)
    val longitudeArc = smallestLongitudeArc(
        coordinates.map { normalizeLongitude(it.first) }.sorted()
    )
    val longitudeSpan = longitudeArc.span.coerceAtLeast(0.15)
    val zoomForLatitude = kotlin.math.ln(8.0 / latitudeSpan) / kotlin.math.ln(2.0)
    val zoomForLongitude = kotlin.math.ln(12.0 / longitudeSpan) / kotlin.math.ln(2.0)
    return minOf(zoomForLatitude, zoomForLongitude).coerceIn(0.0, 4.0)
}

private fun coordinatesForFeature(feature: Feature): List<Pair<Double, Double>> {
    val coordinates = mutableListOf<Pair<Double, Double>>()
    val geometry = feature.geometry()?.toJson()?.let(::JSONObject)
    geometry?.opt("coordinates")?.let { walkCoordinates(it, coordinates) }
    return coordinates
}

private fun walkCoordinates(value: Any, output: MutableList<Pair<Double, Double>>) {
    when (value) {
        is JSONArray -> {
            if (value.length() >= 2 && value.opt(0) is Number && value.opt(1) is Number) {
                output += (value.getDouble(0) to value.getDouble(1))
            } else {
                for (index in 0 until value.length()) {
                    value.opt(index)?.let { walkCoordinates(it, output) }
                }
            }
        }
    }
}

/** Центр и протяжённость минимальной дуги долгот для фокуса карты. */
private data class LongitudeArc(val center: Double, val span: Double)

private fun smallestLongitudeArc(sortedLongitudes: List<Double>): LongitudeArc {
    if (sortedLongitudes.isEmpty()) return LongitudeArc(0.0, 360.0)
    if (sortedLongitudes.size == 1) return LongitudeArc(sortedLongitudes.single(), 0.0)

    var largestGap = -1.0
    var arcStart = sortedLongitudes.first()
    for (index in sortedLongitudes.indices) {
        val current = sortedLongitudes[index]
        val next = if (index == sortedLongitudes.lastIndex) {
            sortedLongitudes.first() + 360.0
        } else {
            sortedLongitudes[index + 1]
        }
        val gap = next - current
        if (gap > largestGap) {
            largestGap = gap
            arcStart = next % 360.0
        }
    }
    val span = (360.0 - largestGap).coerceAtLeast(0.0)
    return LongitudeArc(normalizeLongitude(arcStart + span / 2.0), span)
}

private fun normalizeLongitude(longitude: Double): Double {
    val normalized = (longitude + 180.0) % 360.0
    return (if (normalized < 0.0) normalized + 360.0 else normalized) - 180.0
}
