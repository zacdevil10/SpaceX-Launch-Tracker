package uk.co.zac_h.spacex.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import uk.co.zac_h.spacex.core.ui.ComponentPreviews
import uk.co.zac_h.spacex.core.ui.SpaceXTheme

// The measurements Android's own Settings app uses for its grouped rows: a group has large
// outer corners, and the rows inside it are separated by a thin gap and have small corners.
private val GroupShape = RoundedCornerShape(20.dp)
private val RowShape = RoundedCornerShape(4.dp)
val RowGap = 2.dp
private val RowMinHeight = 56.dp

/** A section heading, such as Theme, above one or more groups. */
@Composable
fun SettingsSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .padding(start = 8.dp, end = 8.dp, top = 24.dp, bottom = 8.dp)
            .semantics { heading() },
    )
}

/**
 * Rows that belong together, drawn as one rounded block the way Android's Settings app does.
 * The group clips its outer corners, so a row never needs to know where it sits in the group.
 */
@Composable
fun SettingsGroup(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(RowGap),
        modifier = modifier
            .fillMaxWidth()
            .clip(GroupShape),
    ) {
        content()
    }
}

/**
 * The card every kind of row is drawn on. [interaction] makes the whole row the touch target,
 * and comes after the clip so the ripple keeps to the row's shape.
 */
@Composable
fun SettingsRow(
    modifier: Modifier = Modifier,
    interaction: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        content = content,
        modifier = modifier
            .fillMaxWidth()
            .clip(RowShape)
            .background(MaterialTheme.colorScheme.surfaceBright)
            .then(interaction)
            .heightIn(min = RowMinHeight)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

/** A row's title, with what it does or its current value underneath. */
@Composable
fun SettingsRowText(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
) {
    Column(modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (summary != null) {
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A setting that's on or off. The whole row is the touch target. */
@Composable
fun SettingsSwitchRow(
    text: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SettingsRow(
        interaction = Modifier.toggleable(
            value = checked,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
    ) {
        SettingsRowText(title = text, summary = description, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(16.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            thumbContent = {
                Icon(
                    imageVector = if (checked) Icons.Filled.Check else Icons.Filled.Close,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                )
            },
        )
    }
}

/** A setting that shows its value under its name and opens something to change it. */
@Composable
fun SettingsValueRow(
    text: String,
    value: String,
    onClick: () -> Unit,
) {
    SettingsRow(interaction = Modifier.clickable(role = Role.Button, onClick = onClick)) {
        SettingsRowText(title = text, summary = value, modifier = Modifier.weight(1f))
    }
}

/** One choice in a group of radio buttons. The whole row is the touch target. */
@Composable
fun SettingsChoiceRow(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    SettingsRow(
        interaction = Modifier.selectable(
            selected = selected,
            role = Role.RadioButton,
            onClick = onClick,
        ),
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(16.dp))
        SettingsRowText(title = text, modifier = Modifier.weight(1f))
    }
}

@ComponentPreviews
@Composable
private fun SettingsGroupPreview() {
    SpaceXTheme {
        Column(
            Modifier
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(16.dp),
        ) {
            SettingsGroup {
                SettingsSwitchRow(
                    text = "Quiet hours",
                    description = "Alerts still arrive, without sound or vibration",
                    checked = true,
                    onCheckedChange = {},
                )
                SettingsValueRow(text = "From", value = "22:00", onClick = {})
                SettingsChoiceRow(text = "System default", selected = true, onClick = {})
            }
        }
    }
}
