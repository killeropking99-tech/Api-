package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Http
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ApiEndpointEntity
import com.example.data.local.EditPresetEntity
import com.example.data.local.RenderJobEntity
import com.example.network.ServerState
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.MethodBadge
import com.example.ui.components.StudioMetricTile
import com.example.ui.theme.LocalStudioColors

@Composable
fun GatewayScreen(
  serverState: ServerState,
  endpoints: List<ApiEndpointEntity>,
  presets: List<EditPresetEntity>,
  renderJobs: List<RenderJobEntity>,
  onToggleServer: () -> Unit,
  onPortChange: (Int) -> Unit,
  onToggleGlobalAuth: (Boolean) -> Unit,
  onQuickFire: (ApiEndpointEntity) -> Unit,
  onCopyUrl: (String) -> Unit,
  onNavigateToEndpoints: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val studioColors = LocalStudioColors.current
  val clipboard = LocalClipboardManager.current

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Hero Banner Card
    item {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .height(176.dp),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, studioColors.border),
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          Image(
            painter = painterResource(id = R.drawable.img_dk_edits_hero),
            contentDescription = "DK Edits API studio banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(
                    MaterialTheme.colorScheme.background.copy(alpha = 0.28f),
                    MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                  ),
                ),
              ),
          )
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
              ) {
                Text(
                  text = stringResource(R.string.brand_subtitle),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
              LivePulseBadge(isOnline = serverState.isRunning)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Text(
                text = "Local REST Gateway • Media Presets & Render Pipeline",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    // Gateway Control Card
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, studioColors.border),
        tonalElevation = 2.dp,
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Base Endpoint",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = serverState.baseUrl,
                style = MaterialTheme.typography.titleLarge.copy(
                  fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                ),
                color = MaterialTheme.colorScheme.primary,
              )
            }
            IconButton(
              onClick = {
                clipboard.setText(AnnotatedString(serverState.baseUrl))
                onCopyUrl(serverState.baseUrl)
              },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("copy_base_url_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.ContentCopy,
                contentDescription = "Copy base URL",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }

          if (!serverState.lastError.isNullOrBlank()) {
            Surface(
              color = studioColors.dangerContainer,
              shape = MaterialTheme.shapes.small,
            ) {
              Text(
                text = serverState.lastError,
                style = MaterialTheme.typography.bodyMedium,
                color = studioColors.danger,
                modifier = Modifier.padding(10.dp),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Button(
              onClick = onToggleServer,
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("server_toggle_button"),
              colors = ButtonDefaults.buttonColors(
                containerColor = if (serverState.isRunning) {
                  studioColors.dangerContainer
                } else {
                  MaterialTheme.colorScheme.primary
                },
                contentColor = if (serverState.isRunning) {
                  studioColors.danger
                } else {
                  MaterialTheme.colorScheme.onPrimary
                },
              ),
              shape = MaterialTheme.shapes.medium,
            ) {
              Icon(
                imageVector = if (serverState.isRunning) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(
                  if (serverState.isRunning) R.string.action_stop_server else R.string.action_start_server,
                ),
                style = MaterialTheme.typography.labelLarge,
              )
            }

            listOf(8080, 8081, 9000).forEach { port ->
              FilterChip(
                selected = serverState.port == port,
                onClick = { onPortChange(port) },
                label = {
                  Text(
                    text = ":$port",
                    style = MaterialTheme.typography.labelMedium,
                  )
                },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.testTag("port_chip_$port"),
              )
            }
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(MaterialTheme.shapes.medium)
              .background(studioColors.elevatedSurface)
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Outlined.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp),
              )
              Column {
                Text(
                  text = "Require X-API-Key Globally",
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = "Enforce active key validation on all routes",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Switch(
              checked = serverState.enforceGlobalAuth,
              onCheckedChange = onToggleGlobalAuth,
              modifier = Modifier.testTag("global_auth_switch"),
            )
          }
        }
      }
    }

    // Telemetry Metrics Row
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StudioMetricTile(
          label = "Routes",
          value = endpoints.count { it.isEnabled }.toString(),
          icon = Icons.Outlined.Http,
          accentColor = MaterialTheme.colorScheme.primary,
          modifier = Modifier.weight(1f),
        )
        StudioMetricTile(
          label = "Requests",
          value = serverState.totalRequests.toString(),
          icon = Icons.Filled.Bolt,
          accentColor = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.weight(1f),
        )
        StudioMetricTile(
          label = "Renders",
          value = renderJobs.size.toString(),
          icon = Icons.Outlined.MovieFilter,
          accentColor = MaterialTheme.colorScheme.tertiary,
          modifier = Modifier.weight(1f),
        )
      }
    }

    // Quick-Fire Core Endpoints
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Quick-Fire Endpoints",
          style = MaterialTheme.typography.titleLarge,
        )
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onNavigateToEndpoints() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "All routes",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = "View all endpoints",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }

    item {
      val featured = endpoints.take(4)
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(featured, key = { it.id }) { ep ->
          Surface(
            modifier = Modifier
              .width(232.dp)
              .clip(MaterialTheme.shapes.medium)
              .clickable { onQuickFire(ep) }
              .testTag("quick_fire_${ep.id}"),
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, studioColors.border),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                MethodBadge(method = ep.method)
                Text(
                  text = "Tap to fire",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Text(
                text = ep.path,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = ep.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    // Live Engine Presets Preview
    item {
      Text(
        text = "DK Edits Engine • Live Presets (${presets.size})",
        style = MaterialTheme.typography.titleLarge,
      )
    }

    items(presets.take(4), key = { it.id }) { preset ->
      Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, studioColors.border),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(10.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(8.dp).size(18.dp),
              )
            }
            Column {
              Text(
                text = preset.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${preset.id} • ${preset.lutCode}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Surface(
            color = studioColors.elevatedSurface,
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = preset.category,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }
    }

    // Latest Render Jobs
    if (renderJobs.isNotEmpty()) {
      item {
        Text(
          text = "Recent Render Pipeline Jobs",
          style = MaterialTheme.typography.titleLarge,
        )
      }
      items(renderJobs.take(3), key = { it.id }) { job ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          color = MaterialTheme.colorScheme.surface,
          shape = MaterialTheme.shapes.medium,
          border = BorderStroke(1.dp, studioColors.border),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = studioColors.success,
                modifier = Modifier.size(18.dp),
              )
              Column {
                Text(
                  text = job.sourceName,
                  style = MaterialTheme.typography.titleMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${job.id} • ${job.presetId} • ${job.resolution} ${job.format}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Text(
              text = "${job.durationMs}ms",
              style = MaterialTheme.typography.labelMedium,
              color = studioColors.success,
            )
          }
        }
      }
    }
  }
}
