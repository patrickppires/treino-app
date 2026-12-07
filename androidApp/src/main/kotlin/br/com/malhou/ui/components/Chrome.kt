package br.com.malhou.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.malhou.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MalhouTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    onSamu: (() -> Unit)? = null,
) {
    TopAppBar(
        title = { Text(title.uppercase(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
            }
        },
        actions = {
            if (onSamu != null) {
                SamuButton(onClick = onSamu, compact = true, modifier = Modifier.padding(end = 8.dp))
            }
        },
    )
}

@Composable
fun MalhouBottomBar(
    selected: String,
    onSelect: (String) -> Unit,
) {
    val items =
        listOf(
            NavItem(stringResource(R.string.nav_train), "home"),
            NavItem(stringResource(R.string.nav_history), "history"),
            NavItem(stringResource(R.string.nav_machines), "machines"),
            NavItem(stringResource(R.string.nav_profile), "profile"),
        )
    MalhouBottomNav(items = items, selectedRoute = selected, onSelect = { onSelect(it.route) })
}

val PrimaryButtonHeight = 56.dp
