package com.example.azimuth_mobile.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import coil.compose.AsyncImage
import com.example.azimuth_mobile.R
import com.example.azimuth_mobile.presentation.theme.nunitoFamily

/**
 * Флаг страны с текстовой заглушкой по ISO-коду, если URL флага отсутствует.
 *
 * Размеры, скругление и размер подписи кода задаются параметрами, поэтому
 * компонент используется и в компактной карточке каталога, и в заголовке
 * экрана похожих стран.
 */
@Composable
fun CountryFlag(
    name: String,
    code: String,
    flagUrl: String?,
    width: Dp,
    height: Dp,
    cornerRadius: Dp,
    codeFontSize: TextUnit,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    Box(
        modifier = modifier.size(width = width, height = height),
        contentAlignment = Alignment.Center
    ) {
        if (flagUrl.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = code,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = nunitoFamily,
                    fontSize = codeFontSize,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            AsyncImage(
                model = flagUrl,
                contentDescription = stringResource(R.string.country_flag, name),
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(cornerRadius)),
                contentScale = contentScale
            )
        }
    }
}
