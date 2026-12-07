package br.com.malhou.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import br.com.malhou.R
import br.com.malhou.domain.Goal
import br.com.malhou.domain.TrainingLevel
import br.com.malhou.domain.TrainingProfile
import br.com.malhou.ui.components.AiTag
import br.com.malhou.ui.components.LastRecordCard
import br.com.malhou.ui.components.MalhouBottomNav
import br.com.malhou.ui.components.NavItem
import br.com.malhou.ui.components.PlateCta
import br.com.malhou.ui.components.SamuButton
import br.com.malhou.ui.components.ZebraStripe
import br.com.malhou.ui.components.rubberFloor
import br.com.malhou.ui.formatEpoch
import br.com.malhou.ui.theme.MalhouText
import br.com.malhou.ui.theme.Space

data class HomeRecord(
    val id: String,
    val startedAtEpochMs: Long,
    val setCount: Int,
    val exerciseCount: Int,
    val active: Boolean,
)

@Composable
fun HomeScreen(
    greeting: String,
    dateLabel: String,
    active: HomeRecord?,
    last: HomeRecord?,
    aiAllowed: Boolean,
    onLog: () -> Unit,
    onContinue: (String) -> Unit,
    onSuggest: () -> Unit,
    onSamu: () -> Unit,
    onTab: (String) -> Unit,
) {
    val tabs =
        listOf(
            NavItem(stringResource(R.string.nav_train), "home"),
            NavItem(stringResource(R.string.nav_history), "history"),
            NavItem(stringResource(R.string.nav_machines), "machines"),
            NavItem(stringResource(R.string.nav_profile), "profile"),
        )
    Column(Modifier.fillMaxSize().rubberFloor().statusBarsPadding()) {
        ZebraStripe()
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.screen)
                .padding(top = Space.l, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1f).padding(end = Space.l)) {
                    Text(
                        dateLabel.uppercase(),
                        style = MalhouText.Eyebrow,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        greeting.uppercase(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                SamuButton(onClick = onSamu)
            }
            if (active != null) {
                PlateCta(
                    kicker = stringResource(R.string.home_kicker_active),
                    title = stringResource(R.string.home_continue),
                    subtitle = stringResource(R.string.history_sets, active.setCount, active.exerciseCount),
                    letter = "T",
                    onClick = { onContinue(active.id) },
                )
            } else {
                PlateCta(
                    kicker = stringResource(R.string.home_kicker_free),
                    title = stringResource(R.string.home_register),
                    subtitle = stringResource(R.string.home_log_sub),
                    letter = "M",
                    onClick = onLog,
                )
            }
            if (last != null) {
                LastRecordCard(
                    eyebrow = stringResource(R.string.home_last),
                    value = last.setCount.toString(),
                    unit = stringResource(R.string.home_sets_unit),
                    detail =
                        listOf(
                            formatEpoch(last.startedAtEpochMs),
                            stringResource(R.string.history_sets, last.setCount, last.exerciseCount),
                        ),
                )
            }
            if (aiAllowed) {
                AiTag(onClick = onSuggest)
            } else {
                Text(stringResource(R.string.age70_note), style = MaterialTheme.typography.bodyMedium)
            }
        }
        MalhouBottomNav(items = tabs, selectedRoute = "home", onSelect = { onTab(it.route) })
    }
}

@Composable
fun Goal.label(): String =
    when (this) {
        Goal.HIPERTROFIA -> stringResource(R.string.goal_hipertrofia)
        Goal.FORCA -> stringResource(R.string.goal_forca)
        Goal.EMAGRECIMENTO -> stringResource(R.string.goal_emagrecimento)
        Goal.SAUDE -> stringResource(R.string.goal_saude)
    }

@Composable
fun TrainingLevel.label(): String =
    when (this) {
        TrainingLevel.INICIANTE -> stringResource(R.string.level_iniciante)
        TrainingLevel.INTERMEDIARIO -> stringResource(R.string.level_intermediario)
        TrainingLevel.AVANCADO -> stringResource(R.string.level_avancado)
    }

@Composable
fun TrainingProfile.label(): String =
    when (this) {
        TrainingProfile.CONSERVADOR -> stringResource(R.string.profile_conservative)
        TrainingProfile.NORMAL -> stringResource(R.string.profile_normal)
    }
