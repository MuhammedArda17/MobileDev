package com.example.mobiledev.ui.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mobiledev.R
import com.example.mobiledev.data.local.ThemeMode

/**
 * Scherm "Profiel": gegevens van de gebruiker, thema kiezen (G4) en uitloggen.
 * Wordt gebruikt als tabblad bij de klant en als apart scherm bij de handelaar
 * (met [onBack] een "Terug"-knop). Bevat geen logica: alles gaat naar de ViewModel.
 */
@Composable
fun ProfileScreen(
    onLogout: () -> Unit,
    onBack: (() -> Unit)? = null,
    viewModel: ProfileViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineMedium)

        if (state.isLoading) {
            CircularProgressIndicator() // G3
        } else {
            ProfileField(R.string.field_name, state.name)
            ProfileField(R.string.field_email, state.email)
            state.roleRes?.let { ProfileField(R.string.profile_role, stringResource(it)) }
        }

        state.errorRes?.let {
            Text(stringResource(it), color = MaterialTheme.colorScheme.error)
        }

        HorizontalDivider()

        Text(stringResource(R.string.profile_theme_title), style = MaterialTheme.typography.titleMedium)
        ThemeOption(ThemeMode.SYSTEM, R.string.theme_system, state.themeMode, viewModel::onThemeSelected)
        ThemeOption(ThemeMode.LIGHT, R.string.theme_light, state.themeMode, viewModel::onThemeSelected)
        ThemeOption(ThemeMode.DARK, R.string.theme_dark, state.themeMode, viewModel::onThemeSelected)

        HorizontalDivider()

        Button(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.action_logout))
        }
        if (onBack != null) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
        }
    }
}

/** Klein label met daaronder de waarde, bv. "E-mailadres" + "jan@mail.com". */
@Composable
private fun ProfileField(@StringRes labelRes: Int, value: String) {
    Column {
        Text(
            stringResource(labelRes),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Eén keuze (radioknop + tekst) voor het thema. */
@Composable
private fun ThemeOption(
    mode: ThemeMode,
    @StringRes labelRes: Int,
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = mode == selected, onClick = { onSelect(mode) }, role = Role.RadioButton)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = mode == selected, onClick = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(labelRes))
    }
}
