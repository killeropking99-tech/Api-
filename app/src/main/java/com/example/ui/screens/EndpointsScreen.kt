package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ApiEndpointEntity
import com.example.ui.components.MethodBadge
import com.example.ui.theme.LocalStudioColors

@Composable
fun EndpointsScreen(
  endpoints: List<ApiEndpointEntity>,
  methodFilter: String,
  searchQuery: String,
  onMethodFilterChange: (String) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onTryEndpoint: (ApiEndpointEntity) -> Unit,
  onToggleAuth: (ApiEndpointEntity) -> Unit,
  onToggleEnabled: (ApiEndpointEntity) -> Unit,
  onDeleteCustom: (Long) -> Unit,
  onCreateEndpoint: (
    method: String,
    path: String,
    title: String,
    description: String,
    statusCode: Int,
    responseTemplate: String,
    requiresAuth: Boolean,
  ) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showCreateDialog by remember { mutableStateOf(false) }
  val studioColors = LocalStudioColors.current

  if (showCreateDialog) {
    BackHandler { showCreateDialog = false }
    CreateEndpointDialog(
      onDismiss = { showCreateDialog = false },
      onConfirm = { method, path, title, desc, status, template, auth ->
        onCreateEndpoint(method, path, title, desc, status, template, auth)
        showCreateDialog = false
      },
    )
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showCreateDialog = true },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.testTag("new_endpoint_fab"),
      ) {
        Icon(
          imageVector = Icons.Filled.Add,
          contentDescription = stringResource(R.string.action_new_endpoint),
        )
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = 16.dp),
    ) {
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = "DK Edits API Routes",
        style = MaterialTheme.typography.headlineMedium,
      )
      Text(
        text = "Live routes served from your embedded gateway. Create custom JSON routes anytime.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(12.dp))

      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text("Filter by path, title, or category...") },
        leadingIcon = {
          Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = "Search endpoints",
          )
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("endpoint_search_input"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(listOf("ALL", "GET", "POST", "PUT", "DELETE")) { method ->
          FilterChip(
            selected = methodFilter == method,
            onClick = { onMethodFilterChange(method) },
            label = { Text(method, style = MaterialTheme.typography.labelMedium) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.testTag("filter_method_$method"),
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      if (endpoints.isEmpty()) {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
          color = MaterialTheme.colorScheme.surface,
          shape = MaterialTheme.shapes.large,
          border = BorderStroke(1.dp, studioColors.border),
        ) {
          Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Route,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(36.dp),
            )
            Text(
              text = "No matching routes",
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = "Adjust your method filter or tap + to define a custom DK Edits endpoint.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(top = 6.dp, bottom = 88.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(endpoints, key = { it.id }) { ep ->
            EndpointCard(
              endpoint = ep,
              onTry = { onTryEndpoint(ep) },
              onToggleAuth = { onToggleAuth(ep) },
              onToggleEnabled = { onToggleEnabled(ep) },
              onDeleteCustom = { onDeleteCustom(ep.id) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EndpointCard(
  endpoint: ApiEndpointEntity,
  onTry: () -> Unit,
  onToggleAuth: () -> Unit,
  onToggleEnabled: () -> Unit,
  onDeleteCustom: () -> Unit,
) {
  val studioColors = LocalStudioColors.current
  Surface(
    modifier = Modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.surface,
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(
      1.dp,
      if (endpoint.isEnabled) studioColors.border else studioColors.border.copy(alpha = 0.4f),
    ),
    tonalElevation = 1.dp,
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          MethodBadge(method = endpoint.method)
          Text(
            text = endpoint.path,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          color = studioColors.elevatedSurface,
          shape = RoundedCornerShape(6.dp),
        ) {
          Text(
            text = if (endpoint.isBuiltIn) "CORE" else "CUSTOM",
            style = MaterialTheme.typography.labelSmall,
            color = if (endpoint.isBuiltIn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = endpoint.title,
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = endpoint.description,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          IconButton(
            onClick = onToggleAuth,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = if (endpoint.requiresAuth) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
              contentDescription = if (endpoint.requiresAuth) "Auth required" else "Public route",
              tint = if (endpoint.requiresAuth) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
          Text(
            text = "${endpoint.hitCount} hits",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (!endpoint.isBuiltIn) {
            IconButton(
              onClick = onDeleteCustom,
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = "Delete custom route",
                tint = studioColors.danger,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Switch(
            checked = endpoint.isEnabled,
            onCheckedChange = { onToggleEnabled() },
          )
          OutlinedButton(
            onClick = onTry,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("try_endpoint_button_${endpoint.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Test", style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }
  }
}

@Composable
private fun CreateEndpointDialog(
  onDismiss: () -> Unit,
  onConfirm: (
    method: String,
    path: String,
    title: String,
    description: String,
    statusCode: Int,
    responseTemplate: String,
    requiresAuth: Boolean,
  ) -> Unit,
) {
  var method by remember { mutableStateOf("GET") }
  var path by remember { mutableStateOf("/v1/filters") }
  var title by remember { mutableStateOf("List Custom Filters") }
  var description by remember { mutableStateOf("Custom DK Edits API endpoint") }
  var statusCodeText by remember { mutableStateOf("200") }
  var requiresAuth by remember { mutableStateOf(false) }
  var responseTemplate by remember {
    mutableStateOf(
      """
      {
        "ok": true,
        "requestId": "{{request_id}}",
        "route": "{{path}}",
        "filters": ["anamorphic", "halide-glow", "vivid-hdr"]
      }
      """.trimIndent(),
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text("Create Custom Endpoint", style = MaterialTheme.typography.titleLarge)
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("GET", "POST", "PUT", "DELETE").forEach { m ->
            FilterChip(
              selected = method == m,
              onClick = { method = m },
              label = { Text(m, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        OutlinedTextField(
          value = path,
          onValueChange = { path = it },
          label = { Text("Route Path") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("custom_endpoint_path_input"),
        )
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = statusCodeText,
          onValueChange = { statusCodeText = it.filter(Char::isDigit).take(3) },
          label = { Text("HTTP Status Code") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Require X-API-Key", style = MaterialTheme.typography.bodyLarge)
          Switch(checked = requiresAuth, onCheckedChange = { requiresAuth = it })
        }
        OutlinedTextField(
          value = responseTemplate,
          onValueChange = { responseTemplate = it },
          label = { Text("JSON Response Body") },
          minLines = 4,
          maxLines = 8,
          textStyle = MaterialTheme.typography.labelMedium,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onConfirm(
            method,
            path,
            title,
            description,
            statusCodeText.toIntOrNull() ?: 200,
            responseTemplate,
            requiresAuth,
          )
        },
        modifier = Modifier.testTag("save_custom_endpoint_button"),
      ) {
        Text("Deploy Route")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}
