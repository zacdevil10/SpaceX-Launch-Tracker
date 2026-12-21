package uk.co.zac_h.spacex.feature.launch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import uk.co.zac_h.spacex.core.ui.LaunchContainer

/** The search field that takes the place of the launch tabs while searching. */
@Composable
internal fun LaunchSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    // Opening search is asking to type, so take focus and raise the keyboard.
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.launches_search_close_description),
                )
            }
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(text = stringResource(R.string.launches_search_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                // Results update as the query is typed, so the search key only hides the keyboard.
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(
                            R.string.launches_search_clear_description,
                        ),
                    )
                }
            }
        }
        HorizontalDivider()
    }
}

/**
 * Stored launches matching the search, upcoming first and then most recent first.
 *
 * @param query the text in the search field. Blank shows a hint rather than results.
 * @param coverage how far back stored launches go, such as "March 2024", or null when no previous
 * launches are stored. Search only reads the device, so the list says where it stops.
 */
@Composable
internal fun LaunchSearchResults(
    query: String,
    results: LazyPagingItems<LaunchItem>,
    coverage: String?,
    selectedLaunchId: String?,
    onItemClick: (LaunchItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (query.isBlank()) {
        Box(modifier = modifier.fillMaxSize()) {
            SearchNote(text = stringResource(R.string.launches_search_hint))
        }
        return
    }

    LazyColumn(modifier = modifier.fillMaxSize()) {
        items(
            count = results.itemCount,
            key = results.itemKey { it.id },
        ) { index ->
            results[index]?.let { launch ->
                LaunchContainer(
                    patch = launch.missionPatch,
                    missionName = launch.missionName,
                    date = launch.launchDate,
                    vehicle = launch.rocket,
                    reused = launch.rocket == "Falcon 9" &&
                        launch.firstStage?.firstOrNull()?.reused == true,
                    landingPad = launch.firstStage?.firstOrNull()?.landingLocation?.let {
                        if (launch.rocket != "Falcon 9" && it == "N/A") null else it
                    },
                    isSelected = selectedLaunchId == launch.id,
                ) {
                    onItemClick(launch)
                }
            }
        }
        // Wait for the first page before saying nothing matched, so the note doesn't flash.
        if (results.loadState.refresh is LoadState.NotLoading) {
            item(key = "search_note") {
                Column {
                    if (results.itemCount == 0) {
                        SearchNote(text = stringResource(R.string.launches_search_no_results))
                    }
                    SearchNote(
                        text = if (coverage != null) {
                            stringResource(R.string.launches_search_coverage, coverage)
                        } else {
                            stringResource(R.string.launches_search_coverage_none)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
    )
}
