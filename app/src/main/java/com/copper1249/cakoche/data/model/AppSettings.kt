package com.copper1249.cakoche.data.model

/**
 * 应用设置（与 iOS SharedStore.AppSettings 对齐）。
 * 小组件 5 个控车按钮的指令；默认与 iOS 主控制区一致。
 */
data class AppSettings(
    val widgetCommands: List<String> = defaultWidgetCommands()
) {
    companion object {
        /** 默认 5 个小组件按钮（闪灯 / 开锁 / 一键闭锁 / 闭锁 / 鸣笛）。 */
        fun defaultWidgetCommands(): List<String> = listOf(
            CarCommand.FlashLight.rawValue,
            CarCommand.UnLockDoor.rawValue,
            CarCommand.OneKeyLock.rawValue,
            CarCommand.LockDoor.rawValue,
            CarCommand.Whistle.rawValue
        )
    }
}
