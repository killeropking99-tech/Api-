package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ApiKeyEntity
import com.example.network.ServerState
import com.example.ui.TesterUiState
import com.example.ui.components.CodeViewerBox
import com.example.ui.components.MethodBadge
import com.example.ui.components.StatusCodePill
import com.example.ui.theme.LocalStudioColors

@Composable
fun TesterScreen(
  testerState: TesterUiState,
  serverState: ServerState,
  apiKeys: List<ApiKeyEntity>,
  onMethodChange: (String) -> Unit,
  onTargetChange: (String) -> Unit,
  onBodyChange: (String) -> Unit,
  onToggleUseApiKey: (Boolean) -> Unit,
  onSelectApiKey: (String) -> Unit,
  onFormatJson: () -> Unit,
  onSendRequest: () -> Unit,
  onCopied: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val studioColors = LocalStudioColors.current
  val clipboard = LocalClipboardManager.current
  var responseTabIndex by remember { mutableIntStateOf(0) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "API Playground",
          style = MaterialTheme.typography.headlineMedium,
        )
        Text(
          text = "Send live HTTP requests to ${serverState.baseUrl} or any external endpoint.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Request Builder Card
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, studioColors.border),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("GET", "POST", "PUT", "DELETE")) { method ->
              FilterChip(
                selected = testerState.method == method,
                onClick = { onMethodChange(method) },
                label = { MethodBadge(method = method) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                ),
                modifier = Modifier.testTag("tester_method_$method"),
              )
            }
          }

          OutlinedTextField(
            value = testerState.targetInput,
            onValueChange = onTargetChange,
            label = { Text("Route or Full URL") },
            placeholder = { Text("/v1/health or http://127.0.0.1:8080/v1/presets") },
            singleLine = true,
            textStyle = MaterialTheme.typography.labelMedium,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("tester_url_input"),
          )

          // X-API-Key Header Controls
          Surface(
            color = studioColors.elevatedSurface,
            shape = MaterialTheme.shapes.medium,
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Key,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "Include X-API-Key Header",
                    style = MaterialTheme.typography.titleMedium,
                  )
                }
                Switch(
                  checked = testerState.useApiKey,
                  onCheckedChange = onToggleUseApiKey,
                  modifier = Modifier.testTag("tester_api_key_switch"),
                )
              }

              if (testerState.useApiKey && apiKeys.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  items(apiKeys, key = { it.id }) { key ->
                    val selected = testerState.selectedApiKeyValue == key.keyValue
                    FilterChip(
                      selected = selected,
                      onClick = { onSelectApiKey(key.keyValue) },
                      label = {
                        Text(
                          text = "${key.label} (${key.scope})",
                          style = MaterialTheme.typography.labelSmall,
                        )
                      },
                      colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.secondary,
                      ),
                    )
                  }
                }
              }
            }
          }

          if (testerState.method in listOf("POST", "PUT", "DELETE")) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "JSON Request Body",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              TextButton(
                onClick = onFormatJson,
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  imageVector = Icons.Outlined.AutoFixHigh,
                  contentDescription = "Format JSON",
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Format JSON")
              }
            }

            OutlinedTextField(
              value = testerState.requestBody,
              onValueChange = onBodyChange,
              placeholder = { Text("{\n  \"key\": \"value\"\n}") },
              minLines = 5,
              maxLines = 10,
              textStyle = MaterialTheme.typography.labelMedium,
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("tester_body_input"),
            )
          }

          Button(
            onClick = onSendRequest,
            enabled = !testerState.isExecuting,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("send_request_button"),
          ) {
            if (testerState.isExecuting) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Executing...", style = MaterialTheme.typography.labelLarge)
            } else {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.action_send_request),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }
    }

    // Response Inspector
    item {
      val result = testerState.lastResult
      if (result == null) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          color = MaterialTheme.colorScheme.surface,
          shape = MaterialTheme.shapes.large,
          border = BorderStroke(1.dp, studioColors.border),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Terminal,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(34.dp),
            )
            Text(
              text = "Ready for Live Request",
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = "Tap Send Request above to invoke DK Edits API over real HTTP/1.1.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          color = MaterialTheme.colorScheme.surface,
          shape = MaterialTheme.shapes.large,
          border = BorderStroke(1.dp, studioColors.border),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                StatusCodePill(
                  statusCode = result.statusCode,
                  statusText = result.statusMessage,
                )
                Surface(
                  color = studioColors.elevatedSurface,
                  shape = RoundedCornerShape(999.dp),
                ) {
                  Text(
                    text = "${result.latencyMs} ms",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }
              Text(
                text = "HTTP/1.1",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            if (!result.errorMessage.isNullOrBlank()) {
              Surface(
                color = studioColors.dangerContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = result.errorMessage,
                  style = MaterialTheme.typography.bodyMedium,
                  color = studioColors.danger,
                  modifier = Modifier.padding(12.dp),
                )
              }
            }

            TabRow(
              selectedTabIndex = responseTabIndex,
              containerColor = studioColors.elevatedSurface,
            ) {
              Tab(
                selected = responseTabIndex == 0,
                onClick = { responseTabIndex = 0 },
                text = { Text("Body") },
              )
              Tab(
                selected = responseTabIndex == 1,
                onClick = { responseTabIndex = 1 },
                text = { Text("Headers (${result.responseHeaders.size})") },
              )
              Tab(
                selected = responseTabIndex == 2,
                onClick = { responseTabIndex = 2 },
                text = { Text("Code") },
              )
            }

            when (responseTabIndex) {
              0 -> {
                CodeViewerBox(
                  title = "JSON Response",
                  code = result.formattedBody.ifBlank { "(Empty response body)" },
                  onCopy = {
                    clipboard.setText(AnnotatedString(result.formattedBody))
                    onCopied("Response JSON copied")
                  },
                )
              }
              1 -> {
                val headersText = if (result.responseHeaders.isEmpty()) {
                  "(No headers received)"
                } else {
                  result.responseHeaders.entries.joinToString("\n") { "${it.key}: ${it.value}" }
                }
                CodeViewerBox(
                  title = "Response Headers",
                  code = headersText,
                  onCopy = {
                    clipboard.setText(AnnotatedString(headersText))
                    onCopied("Headers copied")
                  },
                )
              }
              2 -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  CodeViewerBox(
                    title = "cURL Command",
                    code = testerState.curlSnippet,
                    onCopy = {
                      clipboard.setText(AnnotatedString(testerState.curlSnippet))
                      onCopied("cURL snippet copied")
                    },
                  )
                  CodeViewerBox(
                    title = "Kotlin OkHttp",
                    code = testerState.kotlinSnippet,
                    onCopy = {
                      clipboard.setText(AnnotatedString(testerState.kotlinSnippet))
                      onCopied("Kotlin snippet copied")
                    },
                  )
                }
              }
            }
          }
        }
      }
    }

    // Always allow viewing code snippet even before first run
    if (testerState.lastResult == null) {
      item {
        CodeViewerBox(
          title = "Generated cURL Snippet",
          code = testerState.curlSnippet,
          onCopy = {
            clipboard.setText(AnnotatedString(testerState.curlSnippet))
            onCopied("cURL snippet copied")
          },
        )
      }
    }
  }
}
