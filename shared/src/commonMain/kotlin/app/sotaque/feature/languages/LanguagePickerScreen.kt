package app.sotaque.feature.languages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sotaque.core.Language
import app.sotaque.core.Loadable
import app.sotaque.core.Route
import app.sotaque.designsystem.ButtonKind
import app.sotaque.designsystem.CircleArt
import app.sotaque.designsystem.ErrorScreen
import app.sotaque.designsystem.LoadingScreen
import app.sotaque.designsystem.SotaqueColors
import app.sotaque.designsystem.SqButton
import app.sotaque.designsystem.TicoSays
import app.sotaque.designsystem.languageArt
import app.sotaque.designsystem.solidEdge

@Composable
fun LanguagePickerScreen(viewModel: LanguagePickerViewModel, onEnrolled: (Route) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.destination) {
        state.destination?.let(onEnrolled)
    }

    when (val languages = state.languages) {
        Loadable.Loading -> LoadingScreen()
        is Loadable.Failed -> ErrorScreen(languages.message, viewModel::loadLanguages)
        is Loadable.Loaded -> LanguagePickerContent(state, languages.value, viewModel)
    }
}

@Composable
private fun LanguagePickerContent(state: LanguagePickerUiState, languages: List<Language>, viewModel: LanguagePickerViewModel) {
    Column(
        Modifier.fillMaxSize().background(SotaqueColors.Background).statusBarsPadding().navigationBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TicoSays("Oi! Eu sou o Tico. Qual sotaque você quer pegar?")
        Text("Escolha o idioma", style = MaterialTheme.typography.headlineMedium)

        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(languages, key = { it.code }) { language ->
                LanguageRow(language, selected = language.code == state.selectedCode) {
                    viewModel.onSelectLanguage(language.code)
                }
            }
        }

        Text(
            "Já sabe um pouco? O teste (leitura, vocabulário, escrita e pronúncia) acha o seu nível.",
            style = MaterialTheme.typography.labelMedium,
            color = SotaqueColors.InkMuted,
        )

        state.error?.let { Text(it, color = SotaqueColors.Danger) }

        SqButton(
            text = state.selectedLanguage?.let { "Continuar com ${it.tutorName}" } ?: "Continuar",
            onClick = { viewModel.onConfirm() },
            enabled = state.selectedCode != null && !state.isSaving,
        )
        SqButton(
            "Fazer o teste de nivelamento",
            onClick = { viewModel.onConfirm(test = true) },
            enabled = state.selectedCode != null && !state.isSaving,
            kind = ButtonKind.Secondary,
        )
    }
}

@Composable
private fun LanguageRow(language: Language, selected: Boolean, onClick: () -> Unit) {
    val art = languageArt(language.code)
    val borderColor = if (selected) SotaqueColors.Ink else SotaqueColors.Line

    Row(
        Modifier
            .fillMaxWidth()
            .solidEdge(borderColor, 16.dp)
            .background(if (selected) SotaqueColors.MostardaSoft else SotaqueColors.Surface, MaterialTheme.shapes.medium)
            .border(2.dp, borderColor, MaterialTheme.shapes.medium)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 62.dp)
            .padding(start = 12.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        art?.let { CircleArt(it.flag, 36.dp, pixelated = false) }
        Column(Modifier.weight(1f)) {
            Text(language.name, style = MaterialTheme.typography.labelLarge)
            art?.let { Text(it.greeting, style = MaterialTheme.typography.labelMedium, color = SotaqueColors.InkMuted) }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            art?.let { CircleArt(it.tutor, 36.dp) }
            Text(language.tutorName, style = MaterialTheme.typography.labelSmall, color = SotaqueColors.InkMuted)
        }
    }
}
