package com.copper1249.cakoche.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.copper1249.cakoche.ui.components.DotCnText
import com.copper1249.cakoche.ui.components.DotMatrixText
import com.copper1249.cakoche.ui.theme.Mono

/** 启动占位：黑底点阵品牌字 + 进度环（对齐 iOS CakocheSplash）。 */
@Composable
fun CakocheSplash() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Mono.night),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DotMatrixText(text = "CAKOCHE", size = 26.dp, color = Mono.nightInk)
        Spacer(Modifier.height(18.dp))
        CircularProgressIndicator(color = Mono.nightInk, strokeWidth = 2.dp)
        Spacer(Modifier.height(18.dp))
        DotCnText(text = "正在验证网站授权", size = 9.dp, color = Mono.nightDim)
    }
}
