package com.jyeyeyej.achacha.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.jyeyeyej.achacha.ui.theme.AchachaNavy
import com.jyeyeyej.achacha.ui.theme.AchachaYellow

@Composable
fun AchachaLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(84.dp)) {
        val stroke = size.minDimension * 0.075f
        drawRoundRect(
            color = AchachaYellow,
            cornerRadius = CornerRadius(size.minDimension * 0.28f),
        )
        drawRoundRect(
            color = AchachaNavy,
            topLeft = Offset(size.width * 0.2f, size.height * 0.23f),
            size = Size(size.width * 0.6f, size.height * 0.44f),
            cornerRadius = CornerRadius(size.width * 0.12f),
            style = Stroke(width = stroke),
        )
        drawLine(
            color = AchachaNavy,
            start = Offset(size.width * 0.32f, size.height * 0.42f),
            end = Offset(size.width * 0.68f, size.height * 0.42f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawCircle(Color.White, radius = size.width * 0.07f, center = Offset(size.width * 0.33f, size.height * 0.67f))
        drawCircle(Color.White, radius = size.width * 0.07f, center = Offset(size.width * 0.67f, size.height * 0.67f))
    }
}
