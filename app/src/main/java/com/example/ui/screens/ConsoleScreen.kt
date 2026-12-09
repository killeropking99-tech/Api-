package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ApiKeyEntity
import com.example.data.local.RequestLogEntity
import com.example.ui.components.MethodBadge
import com.example.ui.components.StatusCodePill
import com.example.ui.theme.LocalStudioColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConsoleScreen(
  logs: List<RequestLogEntity>,
  apiKeys: List<ApiKeyEntity>,
  onClearLogs: () -> Unit,
  onCreateKey: (label: String, scope: String, isSandbox: Boolean) -> Unit,
  onToggleKey: (ApiKeyEntity) -> Unit,
  onDeleteKey: (Long) -> Unit,
  onCopied: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedSection by remember { mutableIntStateOf(0) }
  var showCreateKeyDialog by remember { mutableStateOf(false) }
  val studioColors = LocalStudioColors.current
  val clipboard = LocalClipboardManager.current

  if (showCreateKeyDialog) {
    BackHandler { showCreateKeyDialog = false }
    CreateApiKeyDialog(
      onDismiss = { showCreateKeyDialog = false },
      onConfirm = { label, scope, isSandbox ->
        onCreateKey(label, scope, isSandbox)
        showCreateKeyDialog = false
      },
    )
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
  ) {
    Spacer(modifier = Modifier.height(12.dp))
    Text(
      text = "Keys & Traffic Console",
      style = MaterialTheme.typography.headlineMedium,
    )
    Text(
      text = "Monitor live HTTP traffic and manage DK Edits API access credentials.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(12.dp))

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
      SegmentedButton(
        selected = selectedSection == 0,
        onClick = { selectedSection = 0 },
        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
        modifier = Modifier.testTag("tab_traffic_logs"),
      ) {
        Text("Traffic (${logs.size})")
      }
      SegmentedButton(
        selected = selectedSection == 1,
        onClick = { selectedSection = 1 },
        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
        modifier = Modifier.testTag("tab_api_keys"),
      ) {
        Text("API Keys (${apiKeys.size})")
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    if (selectedSection == 0) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Recent Requests",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (logs.isNotEmpty()) {
          OutlinedButton(
            onClick = onClearLogs,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("clear_logs_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.DeleteSweep,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_clear_logs))
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      if (logs.isEmpty()) {
        Surface(
          modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
          color = MaterialTheme.colorScheme.surface,
          shape = MaterialTheme.shapes.large,
          border = BorderStroke(1.dp, studioColors.border),
        ) {
          Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.History,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(36.dp),
            )
            Text("No HTTP requests logged yet", style = MaterialTheme.typography.titleLarge)
            Text(
              text = "Fire any endpoint from Gateway or Playground to see real-time request telemetry.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(logs, key = { it.id }) { log ->
            LogEntryCard(log = log)
          }
        }
      }
    } else {
      Button(
        onClick = { showCreateKeyDialog = true },
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("generate_key_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Add,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.action_new_key))
      }

      Spacer(modifier = Modifier.height(12.dp))

      LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(apiKeys, key = { it.id }) { key ->
          ApiKeyCard(
            apiKey = key,
            onCopy = {
              clipboard.setText(AnnotatedString(key.keyValue))
              onCopied("Copied ${key.label}")
            },
            onToggleActive = { onToggleKey(key) },
            onDelete = { onDeleteKey(key.id) },
          )
        }
      }
    }
  }
}

@Composable
private fun LogEntryCard(log: RequestLogEntity) {
  val studioColors = LocalStudioColors.current
  var expanded by remember { mutableStateOf(false) }
  val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.medium)
      .clickable { expanded = !expanded },
    color = MaterialTheme.colorScheme.surface,
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, studioColors.border),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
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
          MethodBadge(method = log.method)
          Text(
            text = log.path,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        StatusCodePill(statusCode = log.statusCode)
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "${timeFormatter.format(Date(log.timestamp))} • ${log.clientIp} • ${log.latencyMs}ms",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = log.apiKeyUsed ?: "No API Key",
          style = MaterialTheme.typography.labelSmall,
          color = if (log.apiKeyUsed != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      AnimatedVisibility(visible = expanded) {
        Column(
          modifier = Modifier.padding(top = 4.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (log.requestPreview.isNotBlank()) {
            Text(
              text = "Request: ${log.requestPreview}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (log.responsePreview.isNotBlank()) {
            Surface(
              color = studioColors.codeSurface,
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = log.responsePreview,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth().padding(8.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ApiKeyCard(
  apiKey: ApiKeyEntity,
  onCopy: () -> Unit,
  onToggleActive: () -> Unit,
  onDelete: () -> Unit,
) {
  val studioColors = LocalStudioColors.current
  Surface(
    modifier = Modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.surface,
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, studioColors.border),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Outlined.Key,
            contentDescription = null,
            tint = if (apiKey.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = apiKey.label,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          color = studioColors.elevatedSurface,
          shape = RoundedCornerShape(6.dp),
        ) {
          Text(
            text = apiKey.scope,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }

      Surface(
        color = studioColors.codeSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, studioColors.border),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = apiKey.keyValue,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = onCopy,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = Icons.Outlined.ContentCopy,
              contentDescription = "Copy API key",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${apiKey.requestsCount} authenticated calls",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Switch(
            checked = apiKey.isActive,
            onCheckedChange = { onToggleActive() },
          )
          IconButton(
            onClick = onDelete,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = Icons.Outlined.DeleteOutline,
              contentDescription = "Delete key",
              tint = studioColors.danger,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CreateApiKeyDialog(
  onDismiss: () -> Unit,
  onConfirm: (label: String, scope: String, isSandbox: Boolean) -> Unit,
) {
  var label by remember { mutableStateOf("Mobile Editor Client") }
  var scope by remember { mutableStateOf("FULL_ACCESS") }
  var isSandbox by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Generate DK Edits Key", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = label,
          onValueChange = { label = it },
          label = { Text("Client Label") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("new_key_label_input"),
        )
        Text("Access Scope", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf("FULL_ACCESS", "READ_ONLY").forEach { s ->
            FilterChip(
              selected = scope == s,
              onClick = { scope = s },
              label = { Text(s, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Sandbox Prefix (dk_test_)", style = MaterialTheme.typography.bodyLarge)
          Switch(checked = isSandbox, onCheckedChange = { isSandbox = it })
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(label, scope, isSandbox) },
        modifier = Modifier.testTag("confirm_generate_key_button"),
      ) {
        Text("Generate")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}
