package me.mudkip.moememos.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.mudkip.moememos.R
import me.mudkip.moememos.data.model.Account
import me.mudkip.moememos.ext.string
import me.mudkip.moememos.ui.page.common.LocalRootNavController
import me.mudkip.moememos.ui.page.common.RouteName
import me.mudkip.moememos.viewmodel.LocalMemos
import me.mudkip.moememos.viewmodel.LocalUserState
import java.net.URLEncoder

@Composable
fun SideDrawer(
    memosNavController: NavHostController,
    drawerState: DrawerState? = null
) {
    var showHeatMap by remember { mutableStateOf(false) }
    var showStatsSheet by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val memosViewModel = LocalMemos.current
    val userStateViewModel = LocalUserState.current
    val currentAccount by userStateViewModel.currentAccount.collectAsStateWithLifecycle()
    val hasExplore = currentAccount !is Account.Local
    val rootNavController = LocalRootNavController.current
    val navBackStackEntry by memosNavController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val displayName = userStateViewModel.currentUser?.name?.takeIf { it.isNotBlank() }
        ?: R.string.moe_memos.string

    fun isSelected(route: String): Boolean {
        return currentDestination?.hierarchy?.any { it.route == route } == true
    }

    fun isTagSelected(tag: String): Boolean {
        if (!isSelected("${RouteName.TAG}/{tag}")) return false

        val currentTag = navBackStackEntry?.arguments?.getString("tag")
        val encodedTag = URLEncoder.encode(tag, "UTF-8")
        return currentTag == tag || currentTag == encodedTag
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        // Top account title & settings button
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                ActionIconButton(
                    label = stringResource(R.string.settings),
                    onClick = {
                        scope.launch {
                            drawerState?.close()
                            rootNavController.navigate(RouteName.SETTINGS)
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.settings),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Memo / Tag / Active Days stats
        item {
            Stats(
                onDaysClick = {
                    showStatsSheet = true
                }
            )
        }

        // 3-month rounded heatmap
        item {
            if (showHeatMap) {
                Heatmap(
                    onClick = {
                        showStatsSheet = true
                    }
                )
            } else {
                Spacer(modifier = Modifier.height(140.dp))
            }
        }

        item {
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Primary navigation items
        item {
            FlomoDrawerNavItem(
                label = stringResource(R.string.all_memos),
                icon = Icons.Outlined.GridView,
                selected = isSelected(RouteName.MEMOS),
                onClick = {
                    scope.launch {
                        memosNavController.navigate(RouteName.MEMOS) {
                            launchSingleTop = true
                            restoreState = true
                        }
                        drawerState?.close()
                    }
                },
            )
        }
        if (hasExplore) {
            item {
                FlomoDrawerNavItem(
                    label = R.string.explore.string,
                    icon = Icons.Outlined.Home,
                    selected = isSelected(RouteName.EXPLORE),
                    onClick = {
                        scope.launch {
                            memosNavController.navigate(RouteName.EXPLORE) {
                                launchSingleTop = true
                                restoreState = true
                            }
                            drawerState?.close()
                        }
                    },
                )
            }
        }
        item {
            FlomoDrawerNavItem(
                label = R.string.resources.string,
                icon = Icons.Outlined.PhotoLibrary,
                selected = false,
                onClick = {
                    scope.launch {
                        drawerState?.close()
                        rootNavController.navigate(RouteName.RESOURCE)
                    }
                },
            )
        }
        item {
            FlomoDrawerNavItem(
                label = R.string.archived.string,
                icon = Icons.Outlined.Inventory2,
                selected = isSelected(RouteName.ARCHIVED),
                onClick = {
                    scope.launch {
                        memosNavController.navigate(RouteName.ARCHIVED) {
                            launchSingleTop = true
                            restoreState = true
                        }
                        drawerState?.close()
                    }
                },
            )
        }

        item {
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.all_tags),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
        }

        memosViewModel.tags.toList().forEach { tag ->
            item(key = "tag-$tag") {
                TagDrawerItem(
                    tag = tag,
                    selected = isTagSelected(tag),
                    memosNavController = memosNavController,
                    drawerState = drawerState
                )
            }
        }
    }

    if (showStatsSheet) {
        MemoStatsSheet(
            statistics = memosViewModel.statistics,
            onDismiss = { showStatsSheet = false },
        )
    }

    LaunchedEffect(Unit) {
        memosViewModel.loadTags()
        delay(0)
        showHeatMap = true
    }
}

@Composable
private fun FlomoDrawerNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val containerColor = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = contentColor,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
