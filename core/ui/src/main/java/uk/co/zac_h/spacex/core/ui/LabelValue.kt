package uk.co.zac_h.spacex.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun LabelValue(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth(),
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = value,
            textAlign = TextAlign.End,
            modifier = Modifier
                .padding(start = 16.dp),
        )
    }
}

@DynamicThemePreviews
@ComponentPreviews
@Composable
fun LabelValuePreview() {
    LabelValue(
        label = "Label",
        value = "Value",
        modifier = Modifier
            .background(MaterialTheme.colorScheme.background),
    )
}

@DynamicThemePreviews
@ComponentPreviews
@Composable
fun LabelValueMultilinePreview() {
    LabelValue(
        label = "Label",
        value = "Value\nValue 2",
        modifier = Modifier
            .background(MaterialTheme.colorScheme.background),
    )
}
