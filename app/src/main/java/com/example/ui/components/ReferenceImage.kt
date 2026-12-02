package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.LocalImageStorage
import java.io.File

@Composable
fun ReferenceImage(
  imagePath: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
  colorFilter: ColorFilter? = null,
) {
  val drawableResId = remember(imagePath) { LocalImageStorage.resolveDrawableResId(imagePath) }

  if (drawableResId != null) {
    Image(
      painter = painterResource(id = drawableResId),
      contentDescription = contentDescription,
      modifier = modifier,
      contentScale = contentScale,
      colorFilter = colorFilter,
    )
  } else {
    val fileModel = remember(imagePath) { File(imagePath) }
    var loadError by remember(imagePath) { mutableStateOf(false) }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
      if (loadError) {
        Box(
          modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLow),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Outlined.BrokenImage,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(28.dp),
          )
        }
      } else {
        AsyncImage(
          model = fileModel,
          contentDescription = contentDescription,
          modifier = Modifier.fillMaxSize(),
          contentScale = contentScale,
          colorFilter = colorFilter,
          onError = { loadError = true },
        )
      }
    }
  }
}
