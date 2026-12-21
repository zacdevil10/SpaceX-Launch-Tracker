package uk.co.zac_h.spacex.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun Banner(
    modifier: Modifier = Modifier,
    message: String,
    primaryActionLabel: String? = null,
    secondaryActionLabel: String? = null,
    primaryAction: (() -> Unit)? = null,
    secondaryAction: (() -> Unit)? = null,
    primaryActionAsDismiss: Boolean = false,
    secondaryActionAsDismiss: Boolean = false,
    isVisible: Boolean = false,
) {
    var isVisibleInternal by rememberSaveable {
        mutableStateOf(isVisible)
    }

    AnimatedVisibility(
        visible = isVisibleInternal,
        enter = slideInVertically(
            initialOffsetY = { -it },
        ),
        exit = slideOutVertically(
            targetOffsetY = { -it },
        ),
    ) {
        Column(
            modifier = modifier
                .background(MaterialTheme.colorScheme.background),
        ) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .padding(top = 24.dp)
                    .padding(horizontal = 16.dp),
            )
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth(),
            ) {
                TextButton(
                    onClick = {
                        if (secondaryActionAsDismiss) {
                            isVisibleInternal = false
                        } else {
                            secondaryAction?.invoke()
                        }
                    },
                    modifier = Modifier
                        .padding(end = 8.dp, top = 8.dp),
                ) {
                    secondaryActionLabel?.let { Text(text = it) }
                }
                TextButton(
                    onClick = {
                        if (primaryActionAsDismiss) {
                            isVisibleInternal = false
                        } else {
                            primaryAction?.invoke()
                        }
                    },
                    modifier = Modifier
                        .padding(end = 8.dp, top = 8.dp),
                ) {
                    primaryActionLabel?.let { Text(text = it) }
                }
            }
            HorizontalDivider()
        }
    }
}

@DynamicThemePreviews
@ComponentPreviews
@Composable
fun BannerPreview() {
    SpaceXTheme {
        Banner(
            message = "Error Message",
            primaryActionLabel = "Primary",
            secondaryActionLabel = "Secondary",
            isVisible = true,
        )
    }
}
