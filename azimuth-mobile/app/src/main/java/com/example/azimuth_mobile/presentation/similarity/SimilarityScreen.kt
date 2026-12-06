package com.example.azimuth_mobile.presentation.similarity

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.azimuth_mobile.R
import com.example.azimuth_mobile.domain.model.CountryListItem
import com.example.azimuth_mobile.domain.model.SimilarCountry
import com.example.azimuth_mobile.domain.model.SimilarityFeatureComparison
import com.example.azimuth_mobile.presentation.theme.nunitoFamily
import com.example.azimuth_mobile.presentation.theme.nunitoSansFamily
import java.util.Locale

private const val CURRENT_LOCATION_SOURCE = "current"

@Composable
fun SimilarityScreen(
    source: String,
    countries: List<CountryListItem>,
    onBack: () -> Unit,
    onSourceSelected: (String) -> Unit,
    onCountryClick: (Int) -> Unit,
    viewModel: SimilarityViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showSourceSheet by remember { mutableStateOf(false) }
    var switchToCurrentAfterPermission by remember { mutableStateOf(false) }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && switchToCurrentAfterPermission) {
            switchToCurrentAfterPermission = false
            showSourceSheet = false
            onSourceSelected(CURRENT_LOCATION_SOURCE)
        } else if (granted) viewModel.loadCurrentCountry()
        else {
            switchToCurrentAfterPermission = false
            viewModel.onLocationPermissionDenied()
        }
    }

    LaunchedEffect(source) {
        if (source == CURRENT_LOCATION_SOURCE) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) viewModel.loadCurrentCountry()
            else locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        } else {
            viewModel.loadCountry(source)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(start = 8.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        if (state.result != null) {
            val result = requireNotNull(state.result)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (result.referenceCountry.flagUrl.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(width = 80.dp, height = 60.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = result.referenceCountry.code,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontFamily = nunitoFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            AsyncImage(
                                model = result.referenceCountry.flagUrl,
                                contentDescription = stringResource(
                                    R.string.country_flag,
                                    result.referenceCountry.name
                                ),
                                modifier = Modifier
                                    .size(width = 80.dp, height = 60.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                        }
                        Column {
                            Text(
                                text = result.referenceCountry.name,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontFamily = nunitoFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.similar_countries),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = nunitoSansFamily,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
                item {
                    OutlinedButton(
                        onClick = { showSourceSheet = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            stringResource(R.string.change_similarity_source),
                            fontFamily = nunitoSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                }
                if (result.results.isEmpty()) {
                    item {
                        SimilarityMessageCard(
                            title = stringResource(R.string.no_similar_countries),
                            message = stringResource(R.string.no_similar_countries_hint)
                        )
                    }
                } else {
                    items(result.results, key = { it.country.code }) { country ->
                        SimilarCountryCard(
                            country = country,
                            capital = countries.firstOrNull { it.country.code == country.country.code }
                                ?.country?.capital
                                ?: country.country.capital,
                            onClick = { onCountryClick(country.country.id) }
                        )
                    }
                }
            }
        } else if (state.isLoading || state.error == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            val isOffline = state.error == SimilarityError.NETWORK
            val title = when (state.error) {
                SimilarityError.LOCATION_PERMISSION -> R.string.location_permission_needed
                SimilarityError.LOCATION_UNAVAILABLE -> R.string.location_unavailable
                SimilarityError.COUNTRY_UNAVAILABLE -> R.string.similarity_country_unavailable
                SimilarityError.NETWORK -> R.string.no_internet_connection
                SimilarityError.GENERAL, null -> R.string.something_went_wrong
            }
            val message = when (state.error) {
                SimilarityError.NETWORK -> R.string.check_connection
                SimilarityError.LOCATION_PERMISSION -> R.string.location_permission_needed
                SimilarityError.LOCATION_UNAVAILABLE -> R.string.location_unavailable
                SimilarityError.COUNTRY_UNAVAILABLE -> R.string.similarity_country_unavailable
                SimilarityError.GENERAL, null -> R.string.similarity_load_error
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(
                            if (isOffline) R.drawable.ic_wifi_off else R.drawable.ic_error
                        ),
                        contentDescription = null,
                        tint = if (isOffline) MaterialTheme.colorScheme.onSurfaceVariant
                        else androidx.compose.ui.graphics.Color.Unspecified,
                        modifier = Modifier.size(38.dp)
                    )
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    text = stringResource(title),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontFamily = nunitoFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(message),
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = nunitoSansFamily,
                    fontSize = 14.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(role = Role.Button) {
                            if (source == CURRENT_LOCATION_SOURCE) {
                                if (state.error == SimilarityError.LOCATION_PERMISSION) {
                                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                } else {
                                    viewModel.loadCurrentCountry()
                                }
                            } else {
                                viewModel.loadCountry(source)
                            }
                        }
                        .padding(horizontal = 24.dp)
                        .height(48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_retry),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(if (isOffline) R.string.retry else R.string.try_again),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontFamily = nunitoFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showSourceSheet) {
        SimilaritySourceBottomSheet(
            countries = countries,
            onCurrentLocation = {
                showSourceSheet = false
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) onSourceSelected(CURRENT_LOCATION_SOURCE)
                else {
                    switchToCurrentAfterPermission = true
                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
            },
            onCountrySelected = { countryCode ->
                showSourceSheet = false
                onSourceSelected(countryCode)
            },
            onDismiss = { showSourceSheet = false }
        )
    }
}

@Composable
private fun SimilarCountryCard(
    country: SimilarCountry,
    capital: String?,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(width = 52.dp, height = 39.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (country.country.flagUrl.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(5.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = country.country.code,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = nunitoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        AsyncImage(
                            model = country.country.flagUrl,
                            contentDescription = stringResource(R.string.country_flag, country.country.name),
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(5.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        country.country.name,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = nunitoFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            capital?.takeIf(String::isNotBlank)?.let { append(it) }
                            if (country.country.region.isNotBlank()) append(" · ${country.country.region}")
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = nunitoSansFamily,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    stringResource(
                        R.string.similarity_score,
                        String.format(Locale.getDefault(), "%.1f", country.similarityScore)
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = nunitoFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (country.groupDistances.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                country.groupDistances.toSortedMap().entries.forEachIndexed { index, entry ->
                    val group = entry.key
                    val distance = entry.value
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                            thickness = 1.dp
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = similarityGroupLabel(group),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = nunitoFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = String.format(
                                Locale.getDefault(),
                                "%.1f%%",
                                (1.0 - distance) * 100.0
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = nunitoSansFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (country.closestFeatures.isNotEmpty()) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                    thickness = 1.dp
                )
                Text(
                    stringResource(R.string.most_similar_on),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = nunitoFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                country.closestFeatures.forEach { FeatureComparisonLine(it) }
            }
            if (country.largestDifferences.isNotEmpty()) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                    thickness = 1.dp
                )
                Text(
                    stringResource(R.string.biggest_differences),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = nunitoFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                country.largestDifferences.forEach { FeatureComparisonLine(it) }
            }
        }
    }
}

@Composable
private fun FeatureComparisonLine(feature: SimilarityFeatureComparison) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            similarityMetricLabel(feature.metricKey),
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
            fontFamily = nunitoSansFamily,
            fontSize = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                formatMetricValue(feature.referenceValue),
                color = MaterialTheme.colorScheme.primary,
                fontFamily = nunitoSansFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "→",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = nunitoSansFamily,
                fontSize = 12.sp
            )
            Text(
                formatMetricValue(feature.candidateValue),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = nunitoSansFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun similarityMetricLabel(metric: String): String = when (metric) {
    "cost_of_living" -> stringResource(R.string.cost_of_living_index)
    "rent_index" -> stringResource(R.string.rent_index)
    "purchasing_power" -> stringResource(R.string.local_purchasing_power)
    "property_price_to_income" -> stringResource(R.string.property_price_to_income_ratio)
    "safety" -> stringResource(R.string.safety_index)
    "healthcare" -> stringResource(R.string.healthcare_index)
    "cleanliness" -> stringResource(R.string.pollution_index)
    "climate", "climate_comfort_score" -> stringResource(R.string.climate_score)
    "climate_avg_temp" -> stringResource(R.string.similarity_average_temperature)
    "climate_seasonality" -> stringResource(R.string.similarity_climate_seasonality)
    "internet_speed_mbps" -> stringResource(R.string.internet_speed)
    "traffic" -> stringResource(R.string.traffic_index)
    else -> metric.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

private fun formatMetricValue(value: Double): String =
    String.format(Locale.getDefault(), "%.1f", value)

@Composable
private fun similarityGroupLabel(group: String): String = when (group) {
    "economy" -> stringResource(R.string.similarity_group_economy)
    "living_conditions" -> stringResource(R.string.similarity_group_living)
    "climate" -> stringResource(R.string.similarity_group_climate)
    "infrastructure" -> stringResource(R.string.similarity_group_infrastructure)
    else -> group.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

@Composable
private fun SimilarityMessageCard(title: String, message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                title,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = nunitoFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                message,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = nunitoSansFamily,
                fontSize = 14.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimilaritySourceBottomSheet(
    countries: List<CountryListItem>,
    onCurrentLocation: () -> Unit,
    onCountrySelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val visibleCountries = remember(countries, query) {
        countries.filter {
            query.isBlank() ||
                it.country.name.contains(query.trim(), ignoreCase = true) ||
                it.country.code.contains(query.trim(), ignoreCase = true)
        }.sortedBy { it.country.name }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Text(
                stringResource(R.string.choose_similarity_source),
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = nunitoFamily,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onCurrentLocation,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    stringResource(R.string.use_current_location),
                    fontFamily = nunitoSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }
            Spacer(Modifier.height(16.dp))
            SearchField(query) { query = it }
            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp),
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(16.dp)
            ) {
                LazyColumn {
                    if (visibleCountries.isEmpty()) {
                        item {
                            Text(
                                stringResource(R.string.no_countries_found),
                                modifier = Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = nunitoSansFamily,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        items(visibleCountries, key = { it.country.code }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onCountrySelected(item.country.code) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (item.country.flagUrl.isNullOrBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 40.dp, height = 30.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            item.country.code,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontFamily = nunitoFamily,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    AsyncImage(
                                        model = item.country.flagUrl,
                                        contentDescription = stringResource(
                                            R.string.country_flag,
                                            item.country.name
                                        ),
                                        modifier = Modifier
                                            .size(width = 40.dp, height = 30.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Spacer(Modifier.width(16.dp))
                                Text(
                                    item.country.name,
                                    modifier = Modifier.weight(1f),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontFamily = nunitoSansFamily,
                                    fontSize = 14.sp
                                )
                            }
                            if (item != visibleCountries.lastOrNull()) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp)
                                        .height(1.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_search),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            textStyle = TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = nunitoSansFamily,
                fontSize = 14.sp
            ),
            decorationBox = { innerTextField ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_countries),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = nunitoSansFamily,
                            fontSize = 14.sp
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}
