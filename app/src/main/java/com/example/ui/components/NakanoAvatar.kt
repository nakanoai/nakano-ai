package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.NakanoSister

@Composable
fun NakanoAvatar(
  sister: NakanoSister,
  size: Dp,
  modifier: Modifier = Modifier,
  isSelected: Boolean = true,
  shape: Shape = RoundedCornerShape(size * 0.30f),
) {
  val borderWidth = if (isSelected) 2.5.dp else 1.dp
  val borderColor = if (isSelected) {
    sister.accentColor
  } else {
    sister.accentColor.copy(alpha = 0.25f)
  }

  Image(
    painter = painterResource(id = sister.pfpRes),
    contentDescription = "${sister.fullName} portrait",
    contentScale = ContentScale.Crop,
    modifier = modifier
      .size(size)
      .clip(shape)
      .border(width = borderWidth, color = borderColor, shape = shape),
  )
}
