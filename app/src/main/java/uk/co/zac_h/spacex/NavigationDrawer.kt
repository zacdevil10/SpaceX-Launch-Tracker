package uk.co.zac_h.spacex

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import uk.co.zac_h.spacex.core.ui.component.SpaceXNavDrawerHeader
import uk.co.zac_h.spacex.core.ui.component.SpaceXNavDrawerItem

@Composable
fun SpaceXPermanentNavigationDrawerContent(
    modifier: Modifier = Modifier,
    selectedDestination: TopLevelNavigation,
    navigateToTopLevelDestination: (TopLevelNavigation) -> Unit,
) {
    PermanentDrawerSheet(
        modifier = modifier,
        drawerContainerColor = MaterialTheme.colorScheme.inverseOnSurface,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
        ) {
            SpaceXNavDrawerHeader()

            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SpaceXNavDrawerItems(
                    selectedDestination = selectedDestination,
                    navigateToTopLevelDestination = navigateToTopLevelDestination,
                )
            }
        }
    }
}

@Composable
fun SpaceXModalNavigationDrawerContent(
    modifier: Modifier = Modifier,
    selectedDestination: TopLevelNavigation,
    navigateToTopLevelDestination: (TopLevelNavigation) -> Unit,
    drawerState: DrawerState = rememberDrawerState(DrawerValue.Open),
    onDrawerClicked: () -> Unit = {},
) {
    // Given the drawer's state, the sheet closes on system back (with predictive back) instead
    // of letting back navigate the screen behind it.
    ModalDrawerSheet(
        drawerState = drawerState,
        modifier = modifier,
        windowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Vertical + WindowInsetsSides.Start,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
        ) {
            SpaceXNavDrawerHeader(
                onDrawerClicked = onDrawerClicked,
            )

            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SpaceXNavDrawerItems(
                    selectedDestination = selectedDestination,
                    navigateToTopLevelDestination = {
                        navigateToTopLevelDestination(it)
                        onDrawerClicked()
                    },
                )
            }
        }
    }
}

/**
 * The drawer's items: the primary destinations, then everything in More under its own heading.
 * The drawer has room for all of them, so it leaves out the More tab itself.
 */
@Composable
private fun ColumnScope.SpaceXNavDrawerItems(
    selectedDestination: TopLevelNavigation,
    navigateToTopLevelDestination: (TopLevelNavigation) -> Unit,
) {
    TopLevelNavigation.primaryDestinations.forEach { destination ->
        SpaceXNavDrawerItem(
            selected = selectedDestination == destination,
            label = stringResource(destination.label),
            icon = destination.icon,
            navigateToTopLevelDestination = { navigateToTopLevelDestination(destination) },
        )
    }
    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
    Text(
        modifier = Modifier
            .align(Alignment.Start)
            .padding(horizontal = 16.dp),
        text = stringResource(TopLevelNavigation.More.label),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    TopLevelNavigation.moreDestinations.forEach { destination ->
        SpaceXNavDrawerItem(
            selected = selectedDestination == destination,
            label = stringResource(destination.label),
            icon = destination.icon,
            navigateToTopLevelDestination = { navigateToTopLevelDestination(destination) },
        )
    }
}
