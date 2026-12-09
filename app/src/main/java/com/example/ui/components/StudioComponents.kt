package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalStudioColors

@Composable
fun MethodBadge(
  method: String,
  modifier: Modifier = Modifier,
) {
  val studioColors = LocalStudioColors.current
  val upper = method.uppercase()
  val (fg, bg) = when (upper) {
    "GET" -> studioColors.success to studioColors.successContainer
    "POST" -> studioColors.info to studioColors.infoContainer
    "PUT" -> studioColors.warning to studioColors.warningContainer
    "DELETE" -> studioColors.danger to studioColors.dangerContainer
    else -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceVariant
  }
  Surface(
    modifier = modifier,
    color = bg,
    shape = RoundedCornerShape(6.dp),
    border = BorderStroke(1.dp, fg.copy(alpha = 0.45f)),
  ) {
    Text(
      text = upper,
      color = fg,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun StatusCodePill(
  statusCode: Int,
  statusText: String = "",
  modifier: Modifier = Modifier,
) {
  val studioColors = LocalStudioColors.current
  val (fg, bg) = when (statusCode) {
    in 200..299 -> studioColors.success to studioColors.successContainer
    in 300..399 -> studioColors.info to studioColors.infoContainer
    in 400..499 -> studioColors.warning to studioColors.warningContainer
    else -> studioColors.danger to studioColors.dangerContainer
  }
  val label = if (statusText.isNotBlank()) "$statusCode $statusText" else statusCode.toString()
  Surface(
    modifier = modifier,
    color = bg,
    shape = RoundedCornerShape(999.dp),
    border = BorderStroke(1.dp, fg.copy(alpha = 0.45f)),
  ) {
    Text(
      text = label,
      color = fg,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun LivePulseBadge(
  isOnline: Boolean,
  modifier: Modifier = Modifier,
) {
  val studioColors = LocalStudioColors.current
  val dotColor by animateColorAsState(
    targetValue = if (isOnline) studioColors.success else studioColors.danger,
    label = "server_status_color",
  )
  val containerColor = if (isOnline) studioColors.successContainer else studioColors.dangerContainer
  val infiniteTransition = rememberInfiniteTransition(label = "pulse")
  val pulseAlpha by infiniteTransition.animateFloat(
    initialValue = 1f,
    targetValue = if (isOnline) 0.35f else 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 900),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulse_alpha",
  )

  Surface(
    modifier = modifier,
    color = containerColor.copy(alpha = 0.9f),
    shape = RoundedCornerShape(999.dp),
    border = BorderStroke(1.dp, dotColor.copy(alpha = 0.5f)),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
      Box(
        modifier = Modifier
          .size(8.dp)
          .alpha(pulseAlpha)
          .clip(CircleShape)
          .background(dotColor),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = stringResource(if (isOnline) R.string.server_online else R.string.server_offline),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = dotColor,
      )
    }
  }
}

@Composable
fun StudioMetricTile(
  label: String,
  value: String,
  icon: ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  val studioColors = LocalStudioColors.current
  Surface(
    modifier = modifier,
    color = MaterialTheme.colorScheme.surface,
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, studioColors.border),
    tonalElevation = 2.dp,
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = accentColor,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = label,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun CodeViewerBox(
  title: String,
  code: String,
  onCopy: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val studioColors = LocalStudioColors.current
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = studioColors.codeSurface,
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, studioColors.border),
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(studioColors.elevatedSurface)
          .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        IconButton(
          onClick = onCopy,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(
            imageVector = Icons.Outlined.ContentCopy,
            contentDescription = "Copy $title",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      SelectionContainer {
        Text(
          text = code.ifBlank { "{}" },
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(14.dp),
        )
      }
    }
  }
}
