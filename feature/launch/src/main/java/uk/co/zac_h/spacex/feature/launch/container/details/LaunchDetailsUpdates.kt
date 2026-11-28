package uk.co.zac_h.spacex.feature.launch.container.details

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uk.co.zac_h.spacex.core.common.utils.convertDate
import uk.co.zac_h.spacex.core.ui.ComponentPreviews
import uk.co.zac_h.spacex.core.ui.SpaceXTheme
import uk.co.zac_h.spacex.feature.launch.R
import uk.co.zac_h.spacex.feature.launch.UpdateItem

private const val COLLAPSED_UPDATES = 3

/** Launch Library's notes on a launch, newest first. Long lists start collapsed. */
@Composable
fun LaunchDetailsUpdates(
    modifier: Modifier = Modifier,
    updates: List<UpdateItem>
) {
    val uriHandler = LocalUriHandler.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    val shown = if (expanded) updates else updates.take(COLLAPSED_UPDATES)

    OutlinedCard(
        modifier = modifier
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                modifier = Modifier.padding(bottom = 8.dp),
                text = stringResource(id = R.string.launch_updates_label),
                fontWeight = FontWeight.Bold
            )
            shown.forEachIndexed { index, update ->
                if (index > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(text = update.comment)
                val byline = listOfNotNull(
                    update.createdOnMillis?.convertDate()?.takeIf { it.isNotEmpty() },
                    update.author
                ).joinToString(" · ")
                if (byline.isNotEmpty()) {
                    Text(
                        modifier = Modifier.padding(top = 4.dp),
                        text = byline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                update.infoUrl?.let { url ->
                    TextButton(onClick = { uriHandler.openUri(url) }) {
                        Text(text = stringResource(id = R.string.launch_update_source))
                    }
                }
            }
            if (updates.size > COLLAPSED_UPDATES) {
                TextButton(onClick = { expanded = !expanded }) {
                    Text(
                        text = if (expanded) {
                            stringResource(id = R.string.launch_updates_show_fewer)
                        } else {
                            stringResource(id = R.string.launch_updates_show_all, updates.size)
                        }
                    )
                }
            }
        }
    }
}

@ComponentPreviews
@Composable
fun LaunchDetailsUpdatesPreview() {
    SpaceXTheme {
        LaunchDetailsUpdates(
            updates = listOf(
                UpdateItem("2", "Now targeting Nov 29 at 04:39 UTC", "Cosmic_Penguin", null, null),
                UpdateItem("1", "Added launch.", "Cosmic_Penguin", "https://www.spacex.com", null)
            )
        )
    }
}
