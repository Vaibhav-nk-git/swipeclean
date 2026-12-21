package com.swipeclean.app.ui.nav

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.swipeclean.app.AppContainer
import com.swipeclean.app.ui.bin.BinScreen
import com.swipeclean.app.ui.bin.BinViewModel
import com.swipeclean.app.ui.components.AppIcons
import com.swipeclean.app.ui.components.OperationProgressScreen
import com.swipeclean.app.ui.home.HomeScreen
import com.swipeclean.app.ui.home.HomeViewModel
import com.swipeclean.app.ui.preview.PreviewScreen
import com.swipeclean.app.ui.preview.PreviewViewModel
import com.swipeclean.app.ui.sort.SortScreen
import com.swipeclean.app.ui.sort.SortViewModel
import com.swipeclean.app.ui.theme.SwipeCleanTheme

private data class TopTab(
    val route: Route,
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0,
)

@Composable
fun SwipeCleanNav(
    container: AppContainer,
    hasPartialVisualAccess: Boolean,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onShowTour: () -> Unit,
    onAllowFullAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    val binCount by container.repository.observeBinCount()
        .collectAsStateWithLifecycle(initialValue = 0)
    val operationProgress by container.mediaOps.progress
        .collectAsStateWithLifecycle()

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(container.repository),
    )
    val sortViewModel: SortViewModel = viewModel(
        factory = SortViewModel.Factory(container.repository, container.prefs),
    )
    val binViewModel: BinViewModel = viewModel(
        factory = BinViewModel.Factory(container.repository, container.mediaOps),
    )

    val isPreview = destination?.hasRoute<Route.Preview>() == true
    val showBottomBar = !isPreview && operationProgress == null

    val tabs = listOf(
        TopTab(Route.Home, "Home", AppIcons.Home),
        TopTab(Route.Sort, "Sort", AppIcons.SortDeck),
        TopTab(Route.Bin, "Bin", AppIcons.Bin, badgeCount = binCount),
    )

    fun navigateTopLevel(target: Route) {
        navController.navigate(target) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBottomBar) {
                    Box {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            tabs.forEach { tab ->
                                val selected = destination?.hierarchy?.any {
                                    it.hasRoute(tab.route::class)
                                } == true

                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(tab.route) },
                                    icon = {
                                        if (tab.badgeCount > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(
                                                        containerColor = SwipeCleanTheme.semantic.trash,
                                                        contentColor = Color.White,
                                                    ) {
                                                        val label = if (tab.badgeCount > 99) {
                                                            "99+"
                                                        } else {
                                                            tab.badgeCount.toString()
                                                        }
                                                        Text(
                                                            text = label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                        )
                                                    }
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = tab.icon,
                                                    contentDescription = tab.label,
                                                    modifier = Modifier.size(22.dp),
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = tab.label,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = SwipeCleanTheme.semantic.accentSoft,
                                    ),
                                )
                            }
                        }
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Route.Home,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                composable<Route.Home> {
                    HomeScreen(
                        viewModel = homeViewModel,
                        hasPartialVisualAccess = hasPartialVisualAccess,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = onToggleTheme,
                        onShowTour = onShowTour,
                        onAllowFullAccess = onAllowFullAccess,
                        onOpenSort = { kind ->
                            sortViewModel.selectMediaKind(kind)
                            navigateTopLevel(Route.Sort)
                        },
                        onOpenBin = {
                            navigateTopLevel(Route.Bin)
                        },
                        modifier = Modifier.statusBarsPadding(),
                    )
                }

                composable<Route.Sort> {
                    SortScreen(
                        viewModel = sortViewModel,
                        onOpenPreview = { item ->
                            navController.navigate(Route.Preview(item.id))
                        },
                        onOpenBin = {
                            navigateTopLevel(Route.Bin)
                        },
                        modifier = Modifier.statusBarsPadding(),
                    )
                }

                composable<Route.Bin> {
                    BinScreen(
                        viewModel = binViewModel,
                        onOpenPreview = { item ->
                            navController.navigate(Route.Preview(item.id))
                        },
                        onGoToSort = {
                            navigateTopLevel(Route.Sort)
                        },
                        modifier = Modifier.statusBarsPadding(),
                    )
                }

                composable<Route.Preview> { entry ->
                    val route = entry.toRoute<Route.Preview>()
                    val previewViewModel: PreviewViewModel = viewModel(
                        key = "preview_${route.itemId}",
                        factory = PreviewViewModel.Factory(
                            itemId = route.itemId,
                            repository = container.repository,
                            mediaOps = container.mediaOps,
                        ),
                    )
                    PreviewScreen(
                        viewModel = previewViewModel,
                        onClose = { navController.popBackStack() },
                    )
                }
            }
        }

        // Application-scoped delete/restore live progress screen (hides bottom bar & survives rotation)
        val activeProgress = operationProgress
        if (activeProgress != null) {
            BackHandler(enabled = true) {
                if (!activeProgress.isRunning) {
                    container.mediaOps.dismiss()
                }
            }
            OperationProgressScreen(
                progress = activeProgress,
                onCancel = container.mediaOps::cancel,
                onRetryFailed = container.mediaOps::retryFailed,
                onDone = container.mediaOps::dismiss,
            )
        }
    }
}
