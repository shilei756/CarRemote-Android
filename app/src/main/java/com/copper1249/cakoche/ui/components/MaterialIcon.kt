package com.copper1249.cakoche.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * 把 iOS 的 SF Symbol 名（materialIcon 字段）映射到 Material Icons。
 * 安卓用 Material Icons 等价替代 SF Symbols（视觉风格一致：线性、细杆）。
 */
@Composable
fun MaterialIcon(name: String, tint: Color, modifier: Modifier = Modifier) {
    Icon(
        imageVector = materialImageVector(name),
        contentDescription = name,
        tint = tint,
        modifier = modifier
    )
}

private fun materialImageVector(name: String): ImageVector = when (name) {
    "flashlight_on" -> Icons.Filled.FlashlightOn
    "lock_open" -> Icons.Filled.LockOpen
    "lock" -> Icons.Filled.Lock
    "campaign" -> Icons.Filled.Campaign
    "search" -> Icons.Filled.Search
    "local_fire_department" -> Icons.Filled.LocalFireDepartment
    "stop_circle" -> Icons.Filled.StopCircle
    "air" -> Icons.Filled.Air
    "arrow_downward" -> Icons.Filled.ArrowDownward
    "wb_sunny" -> Icons.Filled.WbSunny
    "ac_unit" -> Icons.Filled.AcUnit
    "snowflake" -> Icons.Filled.AcUnit
    "power" -> Icons.Filled.PowerSettingsNew
    "flame" -> Icons.Filled.LocalFireDepartment
    "plus" -> Icons.Filled.Add
    "minus" -> Icons.Filled.Remove
    "arrow.up.right" -> Icons.Filled.NorthEast
    "chevron.right" -> Icons.Filled.ChevronRight
    "chevron.down" -> Icons.Filled.ArrowDropDown
    "arrow.right" -> Icons.Filled.ChevronRight
    "checkmark.seal", "checkmark" -> Icons.Filled.CheckCircle
    "xmark" -> Icons.Filled.Close
    "arrow.clockwise" -> Icons.Filled.Refresh
    "arrow.up" -> Icons.Filled.ArrowUpward
    "arrow.back" -> Icons.Filled.ArrowBack
    "car.side", "car.circle", "car" -> Icons.Filled.DirectionsCar
    "location.fill", "location", "location.at" -> Icons.Filled.LocationOn
    "paintbrush.fill", "paintbrush" -> Icons.Filled.Palette
    "chart.line.uptrend.xyaxis", "chart" -> Icons.Filled.ShowChart
    "info.circle", "info" -> Icons.Filled.Info
    "clock", "history" -> Icons.Filled.History
    "person", "person.crop.circle.fill" -> Icons.Filled.Person
    "pencil", "edit" -> Icons.Filled.Edit
    "arrow.triangle.2.circlepath" -> Icons.Filled.Cached
    else -> Icons.Filled.Search
}
