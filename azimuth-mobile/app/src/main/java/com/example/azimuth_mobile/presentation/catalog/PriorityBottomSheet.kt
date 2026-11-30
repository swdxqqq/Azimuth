package com.example.azimuth_mobile.presentation.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.azimuth_mobile.presentation.theme.nunitoFamily
import com.example.azimuth_mobile.presentation.theme.nunitoSansFamily
import com.example.azimuth_mobile.domain.model.Preference
import com.example.azimuth_mobile.domain.model.TemperaturePreference
import com.example.azimuth_mobile.R
import kotlin.math.roundToInt

private data class PriorityCriterion(
    val metric: String,
    val name: String
)
private val priorityCriteria = listOf(
    PriorityCriterion("safety", "Safety"),
    PriorityCriterion("healthcare", "Healthcare"),
    PriorityCriterion("cleanliness", "Cleanliness"),
    PriorityCriterion("cost_of_living", "Cost of Living"),
    PriorityCriterion("rent_index", "Rent"),
    PriorityCriterion("purchasing_power", "Purchasing Power"),
    PriorityCriterion("property_price_to_income", "Housing Affordability"),
    PriorityCriterion("climate", "Climate Comfort"),
    PriorityCriterion("internet_speed", "Internet Speed"),
    PriorityCriterion("traffic", "Traffic"),
    PriorityCriterion("visa_score", "Visa Access")
)
private val initialPriorities = mapOf(
    "cost_of_living" to 7f,
    "rent_index" to 3f,
    "safety" to 8f,
    "healthcare" to 5f,
    "climate" to 6f,
    "purchasing_power" to 4f
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PriorityBottomSheet(
    onDismiss: () -> Unit,
    onApply: (List<Preference>, TemperaturePreference?) -> Unit
) {
    val priorities = remember {
        mutableStateListOf(
            *priorityCriteria.map { initialPriorities[it.metric] ?: 5f }.toTypedArray()
        )
    }
    val enabledCriteria = remember {
        mutableStateListOf(*List(priorityCriteria.size) { true }.toTypedArray())
    }
    var temperatureEnabled by remember { mutableStateOf(false) }
    var targetTemperature by remember { mutableStateOf(20f) }
    val hasEnabledCriteria = enabledCriteria.any { it }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { androidx.compose.material3.BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Set your priorities",
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = nunitoFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            priorityCriteria.forEachIndexed { index, criterion ->
                PrioritySlider(
                    name = criterion.name,
                    value = priorities[index],
                    enabled = enabledCriteria[index],
                    onEnabledChange = { enabledCriteria[index] = it },
                    onValueChange = { priorities[index] = it }
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Preferred average temperature",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = nunitoSansFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Optional · annual average in °C",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = nunitoSansFamily,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = temperatureEnabled,
                    onCheckedChange = { temperatureEnabled = it }
                )
            }
            if (temperatureEnabled) {
                Text(
                    text = "Target: ${targetTemperature.roundToInt()} °C",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = nunitoSansFamily,
                    fontSize = 14.sp
                )
                Slider(
                    value = targetTemperature,
                    onValueChange = { targetTemperature = it.roundToInt().toFloat() },
                    valueRange = 4f..30f,
                    steps = 25,
                    modifier = Modifier.fillMaxWidth(),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
            if (!hasEnabledCriteria) {
                Text(
                    text = "Enable at least one priority to get recommendations.",
                    color = MaterialTheme.colorScheme.error,
                    fontFamily = nunitoSansFamily,
                    fontSize = 13.sp
                )
            }
            Button(
                onClick = {
                    onApply(
                        priorityCriteria.mapIndexed { index, criterion ->
                            Preference(
                                metric = criterion.metric,
                                priority = priorities[index].roundToInt(),
                                enabled = enabledCriteria[index]
                            )
                        },
                        if (temperatureEnabled) {
                            TemperaturePreference(
                                target = targetTemperature.toDouble(),
                                enabled = true
                            )
                        } else {
                            null
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(top = 4.dp),
                enabled = hasEnabledCriteria,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = "Show recommendations",
                    fontFamily = nunitoFamily,
                    fontWeight = FontWeight.Bold
                )
            }
            TextButton(
                onClick = {
                    priorityCriteria.forEachIndexed { index, criterion ->
                        priorities[index] = initialPriorities[criterion.metric] ?: 5f
                    }
                    enabledCriteria.indices.forEach { index -> enabledCriteria[index] = true }
                    temperatureEnabled = false
                    targetTemperature = 20f
                },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "Reset defaults",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = nunitoSansFamily,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun PrioritySlider(
    name: String,
    value: Float,
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = name,
                modifier = Modifier.weight(1f),
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = nunitoSansFamily,
                fontSize = 14.sp
            )
            Surface(
                modifier = Modifier.size(28.dp),
                shape = CircleShape,
                color = if (enabled) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = value.roundToInt().toString(),
                        color = if (enabled) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = nunitoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
            Switch(checked = enabled, onCheckedChange = onEnabledChange)
        }
        Slider(
            value = value,
            onValueChange = { onValueChange(it.roundToInt().toFloat()) },
            valueRange = 1f..10f,
            steps = 0,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}
