package uk.co.zac_h.spacex.feature.assets.vehicles

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import uk.co.zac_h.spacex.core.common.utils.TextResource
import uk.co.zac_h.spacex.core.ui.DevicePreviews
import uk.co.zac_h.spacex.core.ui.LabelValue
import uk.co.zac_h.spacex.core.ui.SpaceXTheme
import uk.co.zac_h.spacex.core.ui.component.SpaceXAppBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleDetailsScreen(
    modifier: Modifier = Modifier,
    vehicle: VehicleItem,
    isFullscreen: Boolean = true,
    navigateUp: () -> Unit = {},
) {
    Scaffold(
        topBar = {
            if (isFullscreen) {
                SpaceXAppBar(
                    label = vehicle.title.orEmpty(),
                    navigationIcon = Icons.AutoMirrored.Filled.ArrowBack,
                    navigationIconAction = { navigateUp() },
                )
            }
        },
        contentWindowInsets = WindowInsets.ime,
        modifier = modifier.fillMaxSize(),
    ) { contentPadding ->
        VehicleDetailsContent(
            vehicle = vehicle,
            isFullscreen = isFullscreen,
            modifier = Modifier.padding(contentPadding),
        )
    }
}

@Composable
private fun VehicleDetailsContent(
    modifier: Modifier = Modifier,
    vehicle: VehicleItem,
    isFullscreen: Boolean,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxSize(),
    ) {
        item {
            if (isFullscreen) {
                vehicle.imageUrl?.let {
                    AsyncImage(
                        model = it,
                        contentDescription = "",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .height(256.dp)
                            .fillMaxWidth()
                            .clip(CardDefaults.elevatedShape),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
            vehicle.longDescription?.let {
                Text(text = it)
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
        items(vehicle.specs) {
            LabelValue(label = it.label.asString(), value = it.value.asString())
        }
    }
}

@DevicePreviews
@Composable
fun VehicleDetailsContentPreview() {
    SpaceXTheme {
        VehicleDetailsContent(
            vehicle = object : VehicleItem {
                override val id: Any = "id"
                override val title: String = "Title"
                override val imageUrl: String? = null
                override val specs: List<SpecsItem> = listOf(
                    SpecsItem(
                        TextResource.string("Label"),
                        TextResource.string("Value"),
                    ),
                )
                override val longDescription: String = "This is a long description"
            },
            isFullscreen = true,
            modifier = Modifier.background(MaterialTheme.colorScheme.background),
        )
    }
}
