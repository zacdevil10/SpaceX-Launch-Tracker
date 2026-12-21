package uk.co.zac_h.spacex.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.LoremIpsum
import androidx.compose.ui.unit.dp
import uk.co.zac_h.spacex.core.ui.component.DynamicAsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Vehicle(
    modifier: Modifier = Modifier,
    image: String? = null,
    title: String? = null,
    status: String? = null,
    isSelected: Boolean = false,
    navigate: () -> Unit,
    content: @Composable (() -> Unit)? = null,
) {
    val animatedCardBackgroundColor = animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(200, 0, LinearEasing),
        label = "",
    )

    ElevatedCard(
        shape = CardDefaults.elevatedShape,
        colors = CardDefaults.cardColors(
            containerColor = animatedCardBackgroundColor.value,
        ),
        onClick = { navigate() },
        modifier = modifier,
    ) {
        Column {
            image?.let {
                DynamicAsyncImage(
                    model = it,
                    contentDescription = "",
                    placeholder = painterResource(id = R.drawable.ic_rocket),
                    contentScale = ContentScale.Crop,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .height(256.dp)
                        .fillMaxWidth()
                        .clip(CardDefaults.elevatedShape),
                )
            }
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 16.dp, end = 16.dp),
            ) {
                Text(text = title.orEmpty(), style = MaterialTheme.typography.headlineSmall)
                Text(text = status.orEmpty(), modifier = Modifier.align(Alignment.CenterVertically))
            }
            content?.invoke()
            // The whole card is the button: tapping it opens the details.
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@DynamicThemePreviews
@ComponentPreviews
@Composable
fun VehiclePreview(@PreviewParameter(LoremIpsum::class) text: String) {
    SpaceXTheme {
        Vehicle(
            image = "",
            title = "Falcon 1",
            status = "Status",
            navigate = {},
            modifier = Modifier.padding(16.dp),
        ) {
            Text(
                text = text,
                maxLines = 4,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 24.dp),
            )
        }
    }
}
