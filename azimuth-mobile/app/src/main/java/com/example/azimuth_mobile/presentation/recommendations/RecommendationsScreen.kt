package com.example.azimuth_mobile.presentation.recommendations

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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.azimuth_mobile.R
import com.example.azimuth_mobile.presentation.catalog.CatalogUiState
import com.example.azimuth_mobile.presentation.catalog.CountryCard
import com.example.azimuth_mobile.presentation.theme.nunitoFamily
import com.example.azimuth_mobile.presentation.theme.nunitoSansFamily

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
                    }
                }
            }
        }
    }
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
