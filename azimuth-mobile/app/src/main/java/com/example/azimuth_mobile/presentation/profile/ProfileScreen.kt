package com.example.azimuth_mobile.presentation.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.azimuth_mobile.R
import com.example.azimuth_mobile.domain.model.AppLanguage
import com.example.azimuth_mobile.domain.model.AppTheme
import com.example.azimuth_mobile.presentation.theme.nunitoFamily
import com.example.azimuth_mobile.presentation.theme.nunitoSansFamily

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var settingDialog by remember { mutableStateOf<SettingDialog?>(null) }

    LaunchedEffect(state.hasLoggedOut) {
        if (state.hasLoggedOut) onLoggedOut()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = stringResource(R.string.profile_title),
                color = MaterialTheme.colorScheme.onBackground,
                fontFamily = nunitoFamily,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.account_information),
            color = MaterialTheme.colorScheme.onBackground,
            fontFamily = nunitoFamily,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(10.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.email),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = nunitoSansFamily,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = when {
                        state.isLoading -> stringResource(R.string.loading)
                        else -> state.email ?: stringResource(R.string.email_unavailable)
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = nunitoSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(28.dp))
        Text(
            text = stringResource(R.string.preferences),
            color = MaterialTheme.colorScheme.onBackground,
            fontFamily = nunitoFamily,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(10.dp))
        ProfileSettingRow(
            title = stringResource(R.string.language),
            value = when (state.settings.language) {
                AppLanguage.ENGLISH -> stringResource(R.string.english)
                AppLanguage.RUSSIAN -> stringResource(R.string.russian)
            },
            onClick = { settingDialog = SettingDialog.LANGUAGE }
        )
        Spacer(Modifier.height(10.dp))
        ProfileSettingRow(
            title = stringResource(R.string.theme),
            value = when (state.settings.theme) {
                AppTheme.SYSTEM -> stringResource(R.string.theme_system)
                AppTheme.LIGHT -> stringResource(R.string.theme_light)
                AppTheme.DARK -> stringResource(R.string.theme_dark)
            },
            onClick = { settingDialog = SettingDialog.THEME }
        )

        Spacer(Modifier.weight(1f))
        state.error?.let { message ->
            Text(
                text = stringResource(message),
                modifier = Modifier.padding(bottom = 12.dp),
                color = MaterialTheme.colorScheme.error,
                fontFamily = nunitoSansFamily,
                fontSize = 13.sp
            )
        }
        Button(
            onClick = viewModel::logout,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(bottom = 4.dp),
            enabled = !state.isLoggingOut,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            )
        ) {
            if (state.isLoggingOut) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.sign_out),
                        fontFamily = nunitoFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
    settingDialog?.let { dialog ->
        val isLanguageDialog = dialog == SettingDialog.LANGUAGE
        AlertDialog(
            onDismissRequest = { settingDialog = null },
            title = {
                Text(
                    if (isLanguageDialog) stringResource(R.string.language)
                    else stringResource(R.string.theme)
                )
            },
            text = {
                Column {
                    if (isLanguageDialog) {
                        SettingOption(
                            stringResource(R.string.english),
                            selected = state.settings.language == AppLanguage.ENGLISH
                        ) {
                            viewModel.setLanguage(AppLanguage.ENGLISH)
                            settingDialog = null
                        }
                        SettingOption(
                            stringResource(R.string.russian),
                            selected = state.settings.language == AppLanguage.RUSSIAN
                        ) {
                            viewModel.setLanguage(AppLanguage.RUSSIAN)
                            settingDialog = null
                        }
                    } else {
                        SettingOption(
                            stringResource(R.string.theme_system),
                            selected = state.settings.theme == AppTheme.SYSTEM
                        ) {
                            viewModel.setTheme(AppTheme.SYSTEM)
                            settingDialog = null
                        }
                        SettingOption(
                            stringResource(R.string.theme_light),
                            selected = state.settings.theme == AppTheme.LIGHT
                        ) {
                            viewModel.setTheme(AppTheme.LIGHT)
                            settingDialog = null
                        }
                        SettingOption(
                            stringResource(R.string.theme_dark),
                            selected = state.settings.theme == AppTheme.DARK
                        ) {
                            viewModel.setTheme(AppTheme.DARK)
                            settingDialog = null
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { settingDialog = null }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }
}

@Composable
private fun ProfileSettingRow(title: String, value: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = nunitoSansFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = value,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = nunitoSansFamily,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun SettingOption(
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = if (selected) "✓  $label" else label,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurface,
            fontFamily = nunitoSansFamily
        )
    }
}

private enum class SettingDialog {
    LANGUAGE,
    THEME
}
