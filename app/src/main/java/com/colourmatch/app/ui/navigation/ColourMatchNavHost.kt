package com.colourmatch.app.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.colourmatch.app.core.color.RgbColor
import com.colourmatch.app.data.presets.PresetTargetWorkflow
import com.colourmatch.app.ui.boards.BoardsScreen
import com.colourmatch.app.ui.catalog.CatalogScreen
import com.colourmatch.app.ui.components.UseCasesModalSheet
import com.colourmatch.app.ui.scan.ScanScreen
import com.colourmatch.app.ui.visualizer.VisualizerScreen
import kotlinx.coroutines.launch

enum class StudioDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    SCAN("scan", "Scan", Icons.Rounded.CameraAlt),
    VISUALIZER("visualizer", "Visualizer", Icons.Rounded.Wallpaper),
    CATALOG("catalog", "Catalog", Icons.Rounded.Palette),
    BOARDS("boards", "Boards", Icons.Rounded.Bookmark)
}

@Composable
fun ColourMatchNavHost(
    isDarkTheme: Boolean = true,
    onToggleTheme: () -> Unit = {},
    modifier: Modifier = Modifier,
    presetsViewModel: PresetsViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    var selectedVisualizerColor by remember { mutableStateOf<RgbColor?>(null) }
    var showUseCasesModal by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun visualizeColor(rgb: RgbColor) {
        selectedVisualizerColor = rgb
        navigateToTab(StudioDestination.VISUALIZER.route)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            Column {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    StudioDestination.entries.forEach { destination ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == destination.route
                        } == true

                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(destination.route) },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label
                                )
                            },
                            label = {
                                Text(
                                    text = destination.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = StudioDestination.SCAN.route,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(StudioDestination.SCAN.route) {
                    ScanScreen(
                        onVisualizeColor = ::visualizeColor
                    )
                }
                composable(StudioDestination.VISUALIZER.route) {
                    VisualizerScreen(
                        initialColor = selectedVisualizerColor
                    )
                }
                composable(StudioDestination.CATALOG.route) {
                    CatalogScreen(
                        onVisualizeColor = ::visualizeColor
                    )
                }
                composable(StudioDestination.BOARDS.route) {
                    BoardsScreen(
                        onVisualizeColor = ::visualizeColor
                    )
                }
            }

            // Floating Use Cases & Presets pill + Studio Dark/Light toggle
            val isOnScan = currentDestination?.route == StudioDestination.SCAN.route
            if (!isOnScan) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { showUseCasesModal = true },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Use Cases & Presets",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Use Cases",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    SmallFloatingActionButton(
                        onClick = onToggleTheme,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = if (isDarkTheme) "Switch to Studio Light" else "Switch to Studio Dark"
                        )
                    }
                }
            }
        }
    }

    if (showUseCasesModal) {
        UseCasesModalSheet(
            onDismiss = { showUseCasesModal = false },
            onPreviewOnWall = { wallRgb ->
                showUseCasesModal = false
                visualizeColor(wallRgb)
            },
            onSavePresetBoard = { preset ->
                presetsViewModel.savePresetAsBoard(preset) { title ->
                    showUseCasesModal = false
                    navigateToTab(StudioDestination.BOARDS.route)
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Saved \"$title\" mood board")
                    }
                }
            },
            onOpenWorkflow = { target ->
                showUseCasesModal = false
                val route = when (target) {
                    PresetTargetWorkflow.SCAN -> StudioDestination.SCAN.route
                    PresetTargetWorkflow.VISUALIZER -> StudioDestination.VISUALIZER.route
                    PresetTargetWorkflow.CATALOG -> StudioDestination.CATALOG.route
                    PresetTargetWorkflow.BOARDS -> StudioDestination.BOARDS.route
                }
                navigateToTab(route)
            }
        )
    }
}
