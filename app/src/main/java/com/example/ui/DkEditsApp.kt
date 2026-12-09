package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.screens.ConsoleScreen
import com.example.ui.screens.EndpointsScreen
import com.example.ui.screens.GatewayScreen
import com.example.ui.screens.TesterScreen

const val ROUTE_GATEWAY = "gateway"
const val ROUTE_ENDPOINTS = "endpoints"
const val ROUTE_TESTER = "tester"
const val ROUTE_CONSOLE = "console"

private data class StudioDestination(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val studioDestinations = listOf(
  StudioDestination(ROUTE_GATEWAY, R.string.nav_gateway, Icons.Filled.Hub, Icons.Outlined.Hub, "nav_gateway"),
  StudioDestination(ROUTE_ENDPOINTS, R.string.nav_endpoints, Icons.Filled.Route, Icons.Outlined.Route, "nav_endpoints"),
  StudioDestination(ROUTE_TESTER, R.string.nav_tester, Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle, "nav_tester"),
  StudioDestination(ROUTE_CONSOLE, R.string.nav_console, Icons.Filled.Key, Icons.Outlined.Key, "nav_console"),
)

@Composable
fun DkEditsApp(viewModel: DkEditsViewModel) {
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }

  val serverState by viewModel.serverState.collectAsStateWithLifecycle()
  val allEndpoints by viewModel.allEndpoints.collectAsStateWithLifecycle()
  val filteredEndpoints by viewModel.filteredEndpoints.collectAsStateWithLifecycle()
  val methodFilter by viewModel.endpointMethodFilter.collectAsStateWithLifecycle()
  val searchQuery by viewModel.endpointSearchQuery.collectAsStateWithLifecycle()
  val presets by viewModel.presets.collectAsStateWithLifecycle()
  val renderJobs by viewModel.renderJobs.collectAsStateWithLifecycle()
  val apiKeys by viewModel.apiKeys.collectAsStateWithLifecycle()
  val requestLogs by viewModel.requestLogs.collectAsStateWithLifecycle()
  val testerState by viewModel.testerState.collectAsStateWithLifecycle()
  val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

  LaunchedEffect(snackbarMessage) {
    val msg = snackbarMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearSnackbar()
    }
  }

  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination

  val navigateToRoute: (String) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useRail) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            windowInsets = WindowInsets.navigationBars,
          ) {
            studioDestinations.forEach { dest ->
              val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToRoute(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = stringResource(dest.labelRes),
                  )
                },
                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxHeight(),
          ) {
            studioDestinations.forEach { dest ->
              val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToRoute(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = stringResource(dest.labelRes),
                  )
                },
                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
        }

        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.TopCenter,
        ) {
          NavHost(
            navController = navController,
            startDestination = ROUTE_GATEWAY,
            modifier = Modifier
              .fillMaxSize()
              .widthIn(max = 880.dp),
          ) {
            composable(ROUTE_GATEWAY) {
              GatewayScreen(
                serverState = serverState,
                endpoints = allEndpoints,
                presets = presets,
                renderJobs = renderJobs,
                onToggleServer = viewModel::toggleServer,
                onPortChange = viewModel::changePort,
                onToggleGlobalAuth = viewModel::toggleGlobalAuth,
                onQuickFire = { ep ->
                  viewModel.quickFireEndpoint(ep)
                  navigateToRoute(ROUTE_TESTER)
                },
                onCopyUrl = { url -> viewModel.showMessage("Copied $url") },
                onNavigateToEndpoints = { navigateToRoute(ROUTE_ENDPOINTS) },
              )
            }
            composable(ROUTE_ENDPOINTS) {
              EndpointsScreen(
                endpoints = filteredEndpoints,
                methodFilter = methodFilter,
                searchQuery = searchQuery,
                onMethodFilterChange = viewModel::setEndpointMethodFilter,
                onSearchQueryChange = viewModel::setEndpointSearchQuery,
                onTryEndpoint = { ep ->
                  viewModel.loadEndpointIntoTester(ep)
                  navigateToRoute(ROUTE_TESTER)
                },
                onToggleAuth = viewModel::toggleEndpointAuth,
                onToggleEnabled = viewModel::toggleEndpointEnabled,
                onDeleteCustom = viewModel::deleteCustomEndpoint,
                onCreateEndpoint = viewModel::createCustomEndpoint,
              )
            }
            composable(ROUTE_TESTER) {
              TesterScreen(
                testerState = testerState,
                serverState = serverState,
                apiKeys = apiKeys,
                onMethodChange = viewModel::updateTesterMethod,
                onTargetChange = viewModel::updateTesterTarget,
                onBodyChange = viewModel::updateTesterBody,
                onToggleUseApiKey = viewModel::toggleTesterUseApiKey,
                onSelectApiKey = viewModel::selectTesterApiKey,
                onFormatJson = viewModel::formatTesterJson,
                onSendRequest = viewModel::sendTesterRequest,
                onCopied = viewModel::showMessage,
              )
            }
            composable(ROUTE_CONSOLE) {
              ConsoleScreen(
                logs = requestLogs,
                apiKeys = apiKeys,
                onClearLogs = viewModel::clearLogs,
                onCreateKey = viewModel::createApiKey,
                onToggleKey = viewModel::toggleApiKey,
                onDeleteKey = viewModel::deleteApiKey,
                onCopied = viewModel::showMessage,
              )
            }
          }
        }
      }
    }
  }
}
