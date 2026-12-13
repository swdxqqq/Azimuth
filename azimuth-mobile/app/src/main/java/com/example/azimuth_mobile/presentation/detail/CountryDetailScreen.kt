package com.example.azimuth_mobile.presentation.detail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.azimuth_mobile.R
import com.example.azimuth_mobile.domain.model.Country
import com.example.azimuth_mobile.domain.model.CountryCurrencyRate
import com.example.azimuth_mobile.domain.model.CountryDetails
import com.example.azimuth_mobile.domain.model.EconomicHistoryPoint
import com.example.azimuth_mobile.domain.model.EconomicIndicatorDetail
import com.example.azimuth_mobile.domain.model.NewsArticle
import com.example.azimuth_mobile.presentation.detail.map.CountryMap
import com.example.azimuth_mobile.presentation.theme.nunitoFamily
import com.example.azimuth_mobile.presentation.theme.nunitoSansFamily
import java.text.NumberFormat
import java.util.Locale

/** Экран деталей страны: карта, показатели, экономический график, новости и справочная информация. */
@Composable
fun CountryDetailScreen(
    state: CountryDetailUiState,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onFavoriteClick: () -> Unit,
    onFavoriteLongClick: () -> Unit,
    onCompareClick: () -> Unit,
    onSimilarClick: (String) -> Unit,
    onRetry: () -> Unit,
    onNewsClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(start = 8.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = state.details?.country?.name ?: stringResource(R.string.country_details),
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onBackground,
                fontFamily = nunitoFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            when {
                state.isLoading -> CountryDetailLoadingState()
                state.error != null -> CountryDetailFailureState(state.error, onRetry)
                state.details != null -> CountryDetailContent(
                    details = state.details,
                    currencyRate = state.currencyRate,
                    economicHistory = state.economicHistory,
                    isCurrencyLoading = state.isCurrencyLoading,
                    isEconomyLoading = state.isEconomyLoading,
                    isFavorite = isFavorite,
                    onFavoriteClick = onFavoriteClick,
                    onFavoriteLongClick = onFavoriteLongClick,
                    onCompareClick = onCompareClick,
                    onSimilarClick = onSimilarClick,
                    news = state.news,
                    newsRequested = state.newsRequested,
                    isNewsLoading = state.isNewsLoading,
                    newsError = state.newsError,
                    onNewsClick = onNewsClick
                )
            }
        }
    }
}

@Composable
private fun CountryDetailContent(
    details: CountryDetails,
    currencyRate: CountryCurrencyRate?,
    economicHistory: List<EconomicHistoryPoint>,
    isCurrencyLoading: Boolean,
    isEconomyLoading: Boolean,
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit,
    onFavoriteLongClick: () -> Unit,
    onCompareClick: () -> Unit,
    onSimilarClick: (String) -> Unit,
    news: List<NewsArticle>,
    newsRequested: Boolean,
    isNewsLoading: Boolean,
    newsError: NewsLoadError?,
    onNewsClick: () -> Unit
) {
    val countryMetrics = details.metrics
    val purchasingPower = countryMetrics?.purchasingPower?.let { value ->
        MetricHeadline(
            label = stringResource(R.string.local_purchasing_power),
            value = formatNumber(value),
            caption = rankingCaption(
                countryMetrics.purchasingPowerRank,
                countryMetrics.purchasingPowerRankTotal
            )
        )
    }
    val hdiHeadline = MetricHeadline(
        label = stringResource(R.string.human_development_index),
        value = countryMetrics?.hdi?.let { String.format(Locale.US, "%.3f", it) } ?: "—",
        caption = if (countryMetrics?.hdi == null) {
            stringResource(R.string.hdi_unavailable)
        } else {
            listOfNotNull(
                hdiCategoryCaption(countryMetrics.hdiCategory),
                rankingCaption(countryMetrics.hdiRank, countryMetrics.hdiRankTotal)
            ).joinToString(" · ").takeIf(String::isNotBlank)
        }
    )
    val financialMetrics = listOfNotNull(
        indexMetric(stringResource(R.string.cost_of_living_index), countryMetrics?.costOfLiving),
        indexMetric(stringResource(R.string.rent_index), countryMetrics?.rentIndex),
        indexMetric(
            stringResource(R.string.cost_of_living_plus_rent),
            countryMetrics?.costOfLivingPlusRent
        ),
        indexMetric(
            stringResource(R.string.property_price_to_income_ratio),
            countryMetrics?.propertyPriceToIncome
        )
    ) + economicIndicatorMetrics(details.economicIndicators.orEmpty(), isEconomyLoading)
    val qualityMetrics = listOfNotNull(
        indexMetric(stringResource(R.string.safety_index), countryMetrics?.safety),
        indexMetric(stringResource(R.string.healthcare_index), countryMetrics?.healthCare),
        indexMetric(stringResource(R.string.pollution_index), countryMetrics?.pollution),
        indexMetric(stringResource(R.string.traffic_index), countryMetrics?.traffic),
        countryMetrics?.internetSpeed?.let {
            DetailMetric(stringResource(R.string.internet_speed), "${formatNumber(it)} Mbps")
        }
    )
    var showClimateInfo by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            CountryHeaderCard(
                country = details.country,
                isFavorite = isFavorite,
                onFavoriteClick = onFavoriteClick,
                onFavoriteLongClick = onFavoriteLongClick,
                onCompareClick = onCompareClick,
                onSimilarClick = { onSimilarClick(details.country.code) }
            )
        }
        item {
            CountryMap(
                countryName = details.country.name,
                countryCode = details.country.code
            )
        }
        if (financialMetrics.isNotEmpty()) {
            item {
                MetricDataCard(
                    title = stringResource(R.string.financials),
                    headline = purchasingPower,
                    metrics = financialMetrics
                )
            }
        }
        item {
            MetricDataCard(
                title = stringResource(R.string.living_conditions),
                headline = hdiHeadline,
                metrics = qualityMetrics
            )
        }
        if (economicHistory.isNotEmpty()) {
            item {
                EconomicTrendsCard(history = economicHistory)
            }
        }
        countryMetrics?.climate?.let { climateScore ->
            item {
                ClimateScoreCard(
                    score = climateScore,
                    onInfoClick = { showClimateInfo = true }
                )
            }
        }
        item {
            ReferenceInfoCard(
                details = details,
                currencyRate = currencyRate,
                isCurrencyLoading = isCurrencyLoading
            )
        }
        item {
            OutlinedButton(
                onClick = onNewsClick,
                enabled = !isNewsLoading,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                if (isNewsLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = stringResource(R.string.latest_news),
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = nunitoFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        if (newsRequested) {
            when {
                isNewsLoading -> item { NewsLoadingMessage() }
                newsError != null -> item {
                    NewsErrorMessage(error = newsError, onRetry = onNewsClick)
                }
                news.isEmpty() -> item { NewsEmptyMessage() }
                else -> items(
                    items = news,
                    key = { "${it.url}_${it.publishedAt}" }
                ) { article ->
                    NewsArticleCard(article)
                }
            }
        }
    }

    if (showClimateInfo) {
        ClimateScoreInfoDialog(onDismiss = { showClimateInfo = false })
    }
}

@Composable
private fun NewsLoadingMessage() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.loading_news),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = nunitoSansFamily,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun NewsEmptyMessage() {
    Text(
        text = stringResource(R.string.no_news_available),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontFamily = nunitoSansFamily,
        fontSize = 14.sp,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun NewsErrorMessage(error: NewsLoadError, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(
                if (error == NewsLoadError.NoInternet) {
                    R.string.news_connection_error
                } else {
                    R.string.news_load_error
                }
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = nunitoSansFamily,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        TextButton(onClick = onRetry) {
            Text(
                text = stringResource(R.string.retry),
                fontFamily = nunitoFamily,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun NewsArticleCard(article: NewsArticle) {
    val uriHandler = LocalUriHandler.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = article.url.isNotBlank(),
                role = Role.Button
            ) {
                runCatching { uriHandler.openUri(article.url) }
            },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = article.title,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = nunitoFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            val metadata = listOfNotNull(
                article.source?.takeIf(String::isNotBlank),
                article.publishedAt.substringBefore("T").takeIf(String::isNotBlank)
            ).joinToString(" · ")
            if (metadata.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = metadata,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = nunitoSansFamily,
                    fontSize = 12.sp
                )
            }
            article.description?.takeIf(String::isNotBlank)?.let { description ->
                Spacer(Modifier.height(10.dp))
                Text(
                    text = description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = nunitoSansFamily,
                    fontSize = 14.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
            article.category?.takeIf(String::isNotBlank)?.let { category ->
                Spacer(Modifier.height(10.dp))
                Text(
                    text = category.replaceFirstChar { it.uppercase() },
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = nunitoSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CountryHeaderCard(
    country: Country,
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit,
    onFavoriteLongClick: () -> Unit,
    onCompareClick: () -> Unit,
    onSimilarClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CountryFlag(country = country, modifier = Modifier.size(width = 80.dp, height = 60.dp))
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = country.name,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = nunitoFamily,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    val location = listOfNotNull(
                        country.capital?.takeIf(String::isNotBlank),
                        country.region.takeIf(String::isNotBlank)
                    ).joinToString(" · ")
                    Text(
                        text = location,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = nunitoSansFamily,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onCompareClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_compare),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.compare),
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = nunitoFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onSimilarClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_clone),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.similar_button),
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = nunitoFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background)
                        .combinedClickable(
                            role = Role.Button,
                            onClick = onFavoriteClick,
                            onLongClick = onFavoriteLongClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (isFavorite) R.drawable.ic_favorite_filled else R.drawable.ic_favorite
                        ),
                        contentDescription = stringResource(
                            if (isFavorite) {
                                R.string.remove_from_favorites
                            } else {
                                R.string.add_to_favorites
                            }
                        ),
                        tint = if (isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(if (isFavorite) 21.dp else 24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ClimateScoreCard(score: Double, onInfoClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.climate_score),
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = nunitoFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    onClick = onInfoClick,
                    modifier = Modifier.size(32.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_help_outline),
                            contentDescription = stringResource(R.string.climate_score_help),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            ScoreValue(score / 10.0, "out of 10")
        }
    }
}

@Composable
private fun MetricDataCard(
    title: String,
    headline: MetricHeadline? = null,
    metrics: List<DetailMetric>
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = nunitoFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))
            if (headline != null) {
                Text(
                    text = headline.value,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = nunitoFamily,
                    fontSize = 52.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 56.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = headline.label,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = nunitoFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                headline.caption?.let { caption ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = nunitoSansFamily,
                        fontSize = 12.sp
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            MetricGrid(metrics)
        }
    }
}

/** Пара «подпись метрики» и отформатированное значение для сетки показателей. */
private data class DetailMetric(
    val label: String,
    val value: String
)

/** Крупный заголовочный показатель карточки с подписью и пояснением. */
private data class MetricHeadline(
    val label: String,
    val value: String,
    val caption: String? = null
)

@Composable
private fun MetricGrid(metrics: List<DetailMetric>) {
    metrics.chunked(2).forEachIndexed { index, rowMetrics ->
        if (index > 0) Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            rowMetrics.forEach { metric ->
                MetricValueCell(metric, Modifier.weight(1f))
            }
            if (rowMetrics.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun MetricValueCell(metric: DetailMetric, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = metric.label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = nunitoSansFamily,
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = metric.value,
            color = MaterialTheme.colorScheme.onSurface,
            fontFamily = nunitoFamily,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ScoreValue(score: Double, caption: String) {
    Column {
        Text(
            text = formatNumber(score),
            color = MaterialTheme.colorScheme.onSurface,
            fontFamily = nunitoFamily,
            fontSize = 52.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 56.sp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = nunitoSansFamily,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun ReferenceInfoCard(
    details: CountryDetails,
    currencyRate: CountryCurrencyRate?,
    isCurrencyLoading: Boolean
) {
    val currencyCode = currencyRate?.currencyCode?.takeIf { it.isNotBlank() }
    val currencyValue = when {
        isCurrencyLoading -> stringResource(R.string.loading_with_ellipsis)
        currencyCode != null -> currencyCode.uppercase(Locale.ROOT)
        else -> stringResource(R.string.not_available)
    }
    val exchangeRateValue = when {
        isCurrencyLoading -> stringResource(R.string.loading_with_ellipsis)
        currencyRate != null && currencyCode != null ->
            "1 ${currencyCode.uppercase(Locale.ROOT)} = " +
                "${formatExchangeRate(currencyRate.rateToUsd)} USD"
        else -> stringResource(R.string.not_available)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = stringResource(R.string.reference_info),
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = nunitoFamily,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            ReferenceInfoRow(
                stringResource(R.string.population),
                details.population?.let(::formatPopulation) ?: stringResource(R.string.not_available)
            )
            ReferenceInfoRow(stringResource(R.string.language), formatLanguages(details.languages))
            ReferenceInfoRow(stringResource(R.string.currency), currencyValue)
            ReferenceInfoRow(stringResource(R.string.exchange_rate), exchangeRateValue)
            ReferenceInfoRow(
                stringResource(R.string.time_zone),
                details.timezone?.takeIf(String::isNotBlank) ?: stringResource(R.string.not_available)
            )
            ReferenceInfoRow(
                stringResource(R.string.visa_free_destinations),
                details.metrics?.visaScore?.let {
                    stringResource(R.string.countries_count, it.toString())
                } ?: stringResource(R.string.not_available)
            )
        }
    }
}

@Composable
private fun EconomicTrendsCard(history: List<EconomicHistoryPoint>) {
    val points = history.filter { it.year in 2020..2025 }.sortedBy { it.year }
    if (points.isEmpty()) return

    var selectedYear by remember(points) { mutableStateOf(points.last().year) }
    val selectedPoint = points.firstOrNull { it.year == selectedYear } ?: points.last()
    val series = listOf(
        EconomicSeries(R.string.gdp_per_capita_usd, MaterialTheme.colorScheme.primary) { it.gdpPerCapita },
        EconomicSeries(R.string.inflation_percent, Color(0xFF526477)) { it.inflation },
        EconomicSeries(R.string.unemployment_percent, Color(0xFF9A5B50)) { it.unemployment }
    )
    val guideColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = stringResource(R.string.economic_trends),
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = nunitoFamily,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.economic_trends_period),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = nunitoSansFamily,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(12.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                val left = 6.dp.toPx()
                val right = size.width - 6.dp.toPx()
                val top = 10.dp.toPx()
                val bottom = size.height - 10.dp.toPx()
                for (line in 0..2) {
                    val y = top + (bottom - top) * line / 2f
                    drawLine(
                        color = guideColor,
                        start = Offset(left, y),
                        end = Offset(right, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val firstYear = points.first().year
                val lastYear = points.last().year
                series.forEach { metric ->
                    val values = points.map { point ->
                        metric.value(point)?.takeIf { it.isFinite() }
                    }
                    val finiteValues = values.filterNotNull()
                    if (finiteValues.isEmpty()) return@forEach
                    val minimum = finiteValues.minOrNull() ?: return@forEach
                    val maximum = finiteValues.maxOrNull() ?: return@forEach
                    val coordinates = points.mapIndexed { index, point ->
                        val value = values[index]
                        if (value == null) {
                            null
                        } else {
                            val yearFraction = if (lastYear == firstYear) {
                                0.5f
                            } else {
                                (point.year - firstYear).toFloat() / (lastYear - firstYear)
                            }
                            val valueFraction = if (maximum == minimum) {
                                0.5f
                            } else {
                                ((value - minimum) / (maximum - minimum)).toFloat()
                            }
                            Offset(
                                x = left + (right - left) * yearFraction,
                                y = bottom - (bottom - top) * valueFraction
                            )
                        }
                    }
                    for (index in 0 until coordinates.lastIndex) {
                        val start = coordinates[index]
                        val end = coordinates[index + 1]
                        if (start != null && end != null) {
                            drawLine(
                                color = metric.color,
                                start = start,
                                end = end,
                                strokeWidth = 1.75.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    coordinates.filterNotNull().forEach { point ->
                        drawCircle(color = metric.color, radius = 2.75.dp.toPx(), center = point)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                points.forEach { point ->
                    val selected = point.year == selectedYear
                    Surface(
                        onClick = { selectedYear = point.year },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.background
                        }
                    ) {
                        Box(
                            modifier = Modifier.height(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = point.year.toString(),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontFamily = nunitoSansFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            MetricGrid(
                listOf(
                    DetailMetric(
                        stringResource(R.string.gdp_per_capita),
                        selectedPoint.gdpPerCapita?.let(::formatUsd) ?: "—"
                    ),
                    DetailMetric(
                        stringResource(R.string.inflation),
                        selectedPoint.inflation?.let { "${formatNumber(it)}%" } ?: "—"
                    ),
                    DetailMetric(
                        stringResource(R.string.unemployment),
                        selectedPoint.unemployment?.let { "${formatNumber(it)}%" } ?: "—"
                    )
                )
            )
            Spacer(Modifier.height(12.dp))
            series.forEach { metric ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(metric.color)
                    )
                    Text(
                        text = stringResource(metric.labelRes),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = nunitoSansFamily,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.height(5.dp))
            }
        }
    }
}

/** Ряд экономического графика: подпись, цвет линии и значение из точки истории. */
private data class EconomicSeries(
    val labelRes: Int,
    val color: Color,
    val value: (EconomicHistoryPoint) -> Double?
)

@Composable
private fun ReferenceInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(0.8f),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = nunitoSansFamily,
            fontSize = 13.sp
        )
        Text(
            text = value,
            modifier = Modifier.weight(1.2f),
            color = MaterialTheme.colorScheme.onSurface,
            fontFamily = nunitoSansFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CountryFlag(country: Country, modifier: Modifier = Modifier) {
    if (country.flagUrl.isNullOrBlank()) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = country.code,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = nunitoFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    } else {
        AsyncImage(
            model = country.flagUrl,
            contentDescription = stringResource(R.string.country_flag, country.name),
            modifier = modifier.clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
private fun CountryDetailLoadingState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LoadingCard(Modifier.fillMaxWidth().height(170.dp))
        LoadingCard(Modifier.fillMaxWidth().height(150.dp))
        LoadingCard(Modifier.fillMaxWidth().height(180.dp))
        LoadingCard(Modifier.fillMaxWidth().height(180.dp))
    }
}

@Composable
private fun CountryDetailFailureState(error: CountryDetailError, onRetry: () -> Unit) {
    val offline = error == CountryDetailError.NoInternet
    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(280.dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(88.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(
                            id = if (offline) R.drawable.ic_wifi_off else R.drawable.ic_error
                        ),
                        contentDescription = null,
                        tint = if (offline) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(
                    if (offline) R.string.no_internet_connection else R.string.failed_to_load_country
                ),
                color = MaterialTheme.colorScheme.onBackground,
                fontFamily = nunitoFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (offline) {
                    stringResource(R.string.check_connection)
                } else {
                    stringResource(R.string.country_load_error)
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = nunitoSansFamily,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Surface(
                onClick = onRetry,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_retry),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(if (offline) R.string.retry else R.string.try_again),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontFamily = nunitoFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingCard(modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {}
}

private fun indexMetric(label: String, value: Double?): DetailMetric? =
    value?.let { DetailMetric(label, formatNumber(it)) }

@Composable
private fun economicIndicatorMetrics(
    indicators: Map<String, EconomicIndicatorDetail>,
    isLoading: Boolean
): List<DetailMetric> {
    @Composable
    fun metric(key: String, titleRes: Int, format: (Double) -> String): DetailMetric {
        val indicator = indicators[key]
        val title = stringResource(titleRes)
        return when {
            indicator != null -> {
                val isEstimate = indicator.year == 2025 ||
                    indicator.source?.contains("estimate", ignoreCase = true) == true
                val estimateLabel = if (isEstimate) {
                    stringResource(R.string.estimate_suffix)
                } else {
                    ""
                }
                val estimateSuffix = if (isEstimate) " $estimateLabel" else ""
                DetailMetric("$title · ${indicator.year}$estimateSuffix", format(indicator.value))
            }
            isLoading -> DetailMetric(title, stringResource(R.string.loading_with_ellipsis))
            else -> DetailMetric(title, stringResource(R.string.not_available))
        }
    }

    return listOf(
        metric("gdp_per_capita", R.string.gdp_per_capita, ::formatUsd),
        metric("inflation", R.string.inflation, { "${formatNumber(it)}%" }),
        metric("unemployment", R.string.unemployment, { "${formatNumber(it)}%" })
    )
}

@Composable
private fun ClimateScoreInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.climate_score_meaning),
                fontFamily = nunitoFamily,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = stringResource(R.string.climate_score_explanation),
                fontFamily = nunitoSansFamily
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.got_it), fontFamily = nunitoFamily)
            }
        }
    )
}

private fun formatPopulation(value: Long): String =
    NumberFormat.getIntegerInstance(Locale.US).format(value)

@Composable
private fun formatLanguages(languages: List<String>?): String {
    val available = languages.orEmpty().filter(String::isNotBlank)
    if (available.isEmpty()) return stringResource(R.string.not_available)
    val visible = available.take(3).joinToString(", ")
    val remaining = available.size - 3
    return if (remaining > 0) "$visible +$remaining" else visible
}

private fun formatNumber(value: Double): String = String.format(Locale.US, "%.1f", value)

@Composable
private fun rankingCaption(rank: Int?, total: Int?): String? = rank?.let {
    if (total != null) {
        stringResource(R.string.global_rank_of, it, total)
    } else {
        stringResource(R.string.global_rank, it)
    }
}

@Composable
private fun hdiCategoryCaption(category: String?): String? = when (category) {
    "Very high" -> stringResource(R.string.hdi_very_high)
    "High" -> stringResource(R.string.hdi_high)
    "Medium" -> stringResource(R.string.hdi_medium)
    "Low" -> stringResource(R.string.hdi_low)
    else -> null
}

private fun formatUsd(value: Double): String =
    "\$" + NumberFormat.getNumberInstance(Locale.US).format(value.toLong())

private fun formatExchangeRate(value: Double): String = NumberFormat.getNumberInstance(Locale.US).apply {
    minimumFractionDigits = 2
    maximumFractionDigits = 6
}.format(value)
