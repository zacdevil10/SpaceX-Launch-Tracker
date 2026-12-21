package uk.co.zac_h.spacex.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import uk.co.zac_h.spacex.core.billing.Tip
import uk.co.zac_h.spacex.core.billing.TipEvent
import uk.co.zac_h.spacex.core.billing.TipJarState
import uk.co.zac_h.spacex.core.billing.TipSize
import uk.co.zac_h.spacex.core.ui.ComponentPreviews
import uk.co.zac_h.spacex.core.ui.SpaceXTheme

/**
 * Tips through Google Play, each a row showing its price, or the Buy Me a Coffee link for installs
 * from elsewhere.
 */
@Composable
internal fun SupportGroup(
    tipJar: TipJarState,
    tipEvent: TipEvent?,
    onTip: (Tip) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    SettingsGroup {
        SupportMessageRow(text = stringResource(R.string.settings_support_description))
        when (tipJar) {
            TipJarState.Loading -> SupportMessageRow(
                text = stringResource(R.string.settings_tips_loading),
            )

            is TipJarState.Ready -> tipJar.tips.forEach { tip ->
                SettingsValueRow(
                    text = stringResource(tip.size.label),
                    value = tip.price,
                    onClick = { onTip(tip) },
                )
            }

            TipJarState.Unavailable -> SupportMessageRow(
                text = stringResource(R.string.settings_tips_unavailable),
            )

            TipJarState.NotFromPlay -> SettingsRow(
                interaction = Modifier.clickable(role = Role.Button) {
                    uriHandler.openUri(BUY_ME_A_COFFEE_URL)
                },
            ) {
                SettingsRowText(
                    title = stringResource(R.string.settings_buy_me_a_coffee),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (tipEvent != null) {
            SupportMessageRow(
                text = stringResource(
                    when (tipEvent) {
                        TipEvent.THANK_YOU -> R.string.settings_tip_thank_you
                        TipEvent.PENDING -> R.string.settings_tip_pending
                        TipEvent.FAILED -> R.string.settings_tip_failed
                    },
                ),
                color = if (tipEvent == TipEvent.FAILED) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
            )
        }
    }
}

/** A row of plain text in the support group: what tips are for, or how the last one went. */
@Composable
private fun SupportMessageRow(
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    SettingsRow {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = color,
            modifier = Modifier.weight(1f),
        )
    }
}

@get:StringRes
private val TipSize.label: Int
    get() = when (this) {
        TipSize.SMALL -> R.string.settings_tip_small
        TipSize.MEDIUM -> R.string.settings_tip_medium
        TipSize.LARGE -> R.string.settings_tip_large
    }

private const val BUY_ME_A_COFFEE_URL = "https://www.buymeacoffee.com/spacexlaunch"

internal val PreviewTips = TipJarState.Ready(
    listOf(
        Tip("tip_small", TipSize.SMALL, "£1.99"),
        Tip("tip_medium", TipSize.MEDIUM, "£4.99"),
        Tip("tip_large", TipSize.LARGE, "£9.99"),
    ),
)

/** The support group on its own background, since it sits below the fold of the screen preview. */
@Composable
private fun SupportGroupPreview(
    tipJar: TipJarState,
    tipEvent: TipEvent? = null,
) {
    SpaceXTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(16.dp),
        ) {
            SupportGroup(tipJar = tipJar, tipEvent = tipEvent, onTip = {})
        }
    }
}

@ComponentPreviews
@Composable
private fun SupportGroupTipsPreview() {
    SupportGroupPreview(tipJar = PreviewTips, tipEvent = TipEvent.THANK_YOU)
}

@ComponentPreviews
@Composable
private fun SupportGroupNotFromPlayPreview() {
    SupportGroupPreview(tipJar = TipJarState.NotFromPlay)
}
