package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FolderAccent
import com.example.data.local.PracticeStatus
import com.example.ui.theme.LocalStudioColors

@Composable
fun PracticeStatusPill(
  status: PracticeStatus,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
) {
  val studioColors = LocalStudioColors.current
  val (bgColor, contentColor, icon) =
    when (status) {
      PracticeStatus.NOT_STARTED ->
        Triple(
          studioColors.notStartedBg,
          studioColors.notStartedContent,
          Icons.Outlined.RadioButtonUnchecked,
        )
      PracticeStatus.IN_PROGRESS ->
        Triple(
          studioColors.inProgressBg,
          studioColors.inProgressContent,
          Icons.Outlined.Timelapse,
        )
      PracticeStatus.COMPLETED ->
        Triple(
          studioColors.completedBg,
          studioColors.completedContent,
          Icons.Outlined.CheckCircle,
        )
    }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = bgColor,
    contentColor = contentColor,
  ) {
    Row(
      modifier =
        Modifier.padding(
          horizontal = if (compact) 7.dp else 10.dp,
          vertical = if (compact) 3.dp else 4.dp,
        ),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(if (compact) 12.dp else 14.dp),
      )
      Text(
        text = status.label,
        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun CategoryTag(
  category: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(6.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
  ) {
    Text(
      text = category,
      style = MaterialTheme.typography.labelSmall,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
    )
  }
}

@Composable
fun FolderAccentDot(accentName: String, modifier: Modifier = Modifier) {
  val accent =
    runCatching { FolderAccent.valueOf(accentName) }.getOrDefault(FolderAccent.TERRACOTTA)
  Box(modifier = modifier.size(10.dp).clip(CircleShape).background(Color(accent.hex)))
}
