package me.mudkip.moememos.ui.page.memos

import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import androidx.window.core.layout.WindowSizeClass
import me.mudkip.moememos.ui.component.SideDrawer

@Composable
fun MemosPage() {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val memosNavController = rememberNavController()
    MemosNavigationDrawer(
        permanent = windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND),
        drawerContent = { drawerState ->
            SideDrawer(memosNavController = memosNavController, drawerState = drawerState)
        },
    ) { drawerState ->
        MemosNavigation(drawerState = drawerState, navController = memosNavController)
    }
}

@Composable
internal fun MemosNavigationDrawer(
    permanent: Boolean,
    drawerContent: @Composable (DrawerState?) -> Unit,
    content: @Composable (DrawerState?) -> Unit,
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val currentContent = rememberUpdatedState(content)
    // Move the same composition between drawer layouts so navigation and pane
    // selection survive resizing across the permanent-drawer breakpoint.
    val navigation = remember {
        movableContentOf<DrawerState?> { state -> currentContent.value(state) }
    }
    if (permanent) {
        PermanentNavigationDrawer(
            drawerContent = {
                PermanentDrawerSheet(
                    drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ) { drawerContent(null) }
            },
        ) { navigation(null) }
    } else {
        val density = LocalDensity.current
        val containerWidth = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
        val modalDrawerWidth = (containerWidth * 0.78f).coerceIn(260.dp, 312.dp)
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    drawerState = drawerState,
                    drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.width(modalDrawerWidth),
                ) { drawerContent(drawerState) }
            },
        ) { navigation(drawerState) }
    }
}
