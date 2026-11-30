package com.copper1249.cakoche.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.copper1249.cakoche.ui.theme.Mono

/**
 * 极简细线分隔（1px 发丝线，替代卡片边框）。
 * 对齐 iOS Hairline：.frame(height: 0.5)。
 */
@Composable
fun Hairline(
    color: Color = Mono.paperHair,
    modifier: Modifier = Modifier
) {
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = 0.5.dp,
        color = color
    )
}
