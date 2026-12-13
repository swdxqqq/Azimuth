package com.example.azimuth_mobile.presentation.recommendations

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.azimuth_mobile.R
import com.example.azimuth_mobile.domain.model.RecommendationCriterionExplanation
import com.example.azimuth_mobile.domain.model.RecommendationExplanation
import com.example.azimuth_mobile.presentation.catalog.CatalogUiState
import com.example.azimuth_mobile.presentation.catalog.CountryCard
import com.example.azimuth_mobile.presentation.theme.nunitoFamily
import com.example.azimuth_mobile.presentation.theme.nunitoSansFamily

/** Экран рекомендаций: карточки стран, отсортированные backend по приоритетам, с пояснением score. */
@Composable
fun RecommendationsScreen(
    state: CatalogUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onCountryClick: (Int) -> Unit,
    onFavoriteClick: (Int) -> Unit,
    onFavoriteLongClick: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.back_to_catalog),
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.padding(start = 8.dp)) {
                Text(
                    text = stringResource(R.string.your_recommendations),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontFamily = nunitoFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = stringResource(R.string.countries_matched_to_priorities),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = nunitoSansFamily,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.isRecommendationsLoading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }

                state.recommendationsError != null -> MessageState(
                    title = stringResource(R.string.could_not_load_recommendations),
                    message = state.recommendationsError,
                    actionLabel = stringResource(R.string.retry_recommendations),
                    onAction = onRetry,
                    showRetryIcon = true
                )

                state.recommendationCountries.isEmpty() -> MessageState(
                    title = stringResource(R.string.no_recommendations_yet),
                    message = stringResource(R.string.adjust_priorities_hint),
                    actionLabel = stringResource(R.string.back_to_catalog_action),
                    onAction = onBack
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(state.recommendationCountries, key = { it.item.country.id }) { recommendation ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.surface)
                        ) {
                            CountryCard(
                                item = recommendation.item,
                                isFavorite = recommendation.item.country.id in state.favoriteIds,
                                onFavoriteClick = { onFavoriteClick(recommendation.item.country.id) },
                                onFavoriteLongClick = {
                                    onFavoriteLongClick(recommendation.item.country.id)
                                },
                                onCountryClick = { onCountryClick(recommendation.item.country.id) },
                                recommendationRank = recommendation.rank,
                                recommendationScore = recommendation.score
                            )
                            recommendation.explanation?.let { explanation ->
                                RecommendationExplanationCard(explanation)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecommendationExplanationCard(explanation: RecommendationExplanation) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                .background(MaterialTheme.colorScheme.surface)
                .clickable { expanded = !expanded }
                .padding(start = 16.dp, end = 14.dp, top = 1.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.show_explanation),
                color = MaterialTheme.colorScheme.primary,
                fontFamily = nunitoSansFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (expanded) "−" else "+",
                color = MaterialTheme.colorScheme.primary,
                fontFamily = nunitoFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
        if (expanded) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    explanation.criteria
                        .sortedByDescending { it.weight }
                        .forEachIndexed { index, criterion ->
                            RecommendationCriterionRow(criterion)
                            if (index < explanation.criteria.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    explanation.temperature?.let { temperature ->
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        Text(
                            text = stringResource(
                                R.string.recommendation_temperature_explanation,
                                temperature.target,
                                temperature.fit * 100.0
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = nunitoSansFamily,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecommendationCriterionRow(criterion: RecommendationCriterionExplanation) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = recommendationMetricLabel(criterion.metricKey),
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = nunitoSansFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(
                    R.string.recommendation_criterion_details,
                    criterion.group,
                    criterion.priority,
                    criterion.weight * 100.0
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = nunitoSansFamily,
                fontSize = 11.sp
            )
        }
        Text(
            text = stringResource(
                R.string.recommendation_metric_score,
                criterion.normalizedScore
            ),
            color = MaterialTheme.colorScheme.primary,
            fontFamily = nunitoFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun recommendationMetricLabel(metricKey: String): String = when (metricKey) {
    "safety" -> stringResource(R.string.metric_safety)
    "healthcare" -> stringResource(R.string.metric_healthcare)
    "cleanliness" -> stringResource(R.string.metric_cleanliness)
    "cost_of_living" -> stringResource(R.string.metric_cost_of_living)
    "rent_index" -> stringResource(R.string.metric_rent)
    "purchasing_power" -> stringResource(R.string.metric_purchasing_power)
    "property_price_to_income" -> stringResource(R.string.metric_housing_affordability)
    "climate" -> stringResource(R.string.metric_climate)
    "internet_speed" -> stringResource(R.string.metric_internet_speed)
    "traffic" -> stringResource(R.string.metric_traffic)
    "visa_score" -> stringResource(R.string.metric_visa_access)
    else -> metricKey
}

@Composable
private fun MessageState(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    showRetryIcon: Boolean = false
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onBackground,
            fontFamily = nunitoFamily,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = nunitoSansFamily,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onAction) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showRetryIcon) {
                    Icon(
                        painter = painterResource(R.drawable.ic_retry),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(actionLabel, fontFamily = nunitoFamily, fontWeight = FontWeight.Bold)
            }
        }
    }
}
